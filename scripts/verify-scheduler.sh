#!/usr/bin/env bash
set -u
BASE=http://localhost:8080
SSH_KEY="C:/Users/surpr/.ssh/id_ed25519"
SQL() { ssh -i "$SSH_KEY" root@192.168.113.101 "docker exec mysql84 mysql -uroot -p'Mysql#8.4@Vm2026' -N -e \"$1\"" 2>/dev/null; }
JSON() { python -c "import sys,json;d=json.load(sys.stdin);print($1)"; }

LOGIN=$(curl -s -X POST $BASE/api/app/auth/login -H 'Content-Type: application/json' -d '{"code":"sched_test3"}')
UT=$(echo "$LOGIN" | JSON "d['data']['token']")
echo "user token ok"

ADDR=$(curl -s -X POST $BASE/api/app/addresses -H "Authorization: Bearer $UT" -H 'Content-Type: application/json' \
  -d '{"receiver":"Sched Test","phone":"13800002222","province":"Shanghai","city":"Shanghai","district":"Xuhui","detail":"No.1 Test Road","isDefault":1}')
AID=$(echo "$ADDR" | JSON "d['data']['id']")
echo "address id=$AID"

poll_status() {
  local id=$1 expect=$2 label=$3
  for i in $(seq 1 8); do
    sleep 12
    ST=$(curl -s $BASE/api/app/orders/$id -H "Authorization: Bearer $UT" | JSON "d['data']['order']['status']")
    echo "[$label] poll $i status=$ST"
    if [ "$ST" = "$expect" ]; then return 0; fi
  done
  return 1
}

ORD1=$(curl -s -X POST $BASE/api/app/orders -H "Authorization: Bearer $UT" -H 'Content-Type: application/json' \
  -d "{\"addressId\":$AID,\"productId\":9,\"skuId\":14,\"quantity\":1}" | JSON "d['data']['orderId']")
echo "timeout order id=$ORD1"
SQL "select concat('stock before=', stock) from mall.product_sku where id=14; update mall.mall_order set created_at = NOW() - INTERVAL 31 MINUTE where id=$ORD1;"
if poll_status "$ORD1" 4 "超时关单"; then echo "TIMEOUT-CLOSE OK"; else echo "TIMEOUT-CLOSE FAILED"; fi
SQL "select concat('stock after=', stock) from mall.product_sku where id=14; select concat('order status=', status, ' cancel=', ifnull(cancel_time,'')) from mall.mall_order where id=$ORD1;"

ORD2=$(curl -s -X POST $BASE/api/app/orders -H "Authorization: Bearer $UT" -H 'Content-Type: application/json' \
  -d "{\"addressId\":$AID,\"productId\":9,\"skuId\":14,\"quantity\":1}" | JSON "d['data']['orderId']")
echo "autoconfirm order id=$ORD2"
curl -s -X POST $BASE/api/app/orders/$ORD2/pay -H "Authorization: Bearer $UT" -H 'Content-Type: application/json' -d '{}' >/dev/null
AT=$(curl -s -X POST $BASE/api/admin/auth/login -H 'Content-Type: application/json' -d '{"username":"admin","password":"admin123"}' | JSON "d['data']['token']")
curl -s -X POST $BASE/api/admin/orders/$ORD2/ship -H "Authorization: Bearer $AT" -H 'Content-Type: application/json' \
  -d '{"company":"SF Express","trackingNo":"SF1234567890"}' >/dev/null
SQL "update mall.mall_order set ship_time = NOW() - INTERVAL 8 DAY where id=$ORD2; select concat('order ', id, ' status=', status, ' ship_time=', ship_time) from mall.mall_order where id=$ORD2;"
if poll_status "$ORD2" 3 "自动收货"; then echo "AUTO-CONFIRM OK"; else echo "AUTO-CONFIRM FAILED"; fi
SQL "select concat('order ', id, ' status=', status, ' finish=', ifnull(finish_time,'')) from mall.mall_order where id=$ORD2;"

printf '%s' "$UT" > /tmp/sched3_token.txt
printf '%s\n%s' "$ORD1" "$ORD2" > /tmp/sched3_orders.txt