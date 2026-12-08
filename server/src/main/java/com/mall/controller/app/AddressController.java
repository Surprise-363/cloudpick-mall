package com.mall.controller.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mall.common.AuthContext;
import com.mall.common.BusinessException;
import com.mall.common.Result;
import com.mall.dto.AddressReq;
import com.mall.entity.Address;
import com.mall.mapper.AddressMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/app/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressMapper addressMapper;

    @GetMapping
    public Result<List<Address>> list() {
        Long userId = AuthContext.id();
        return Result.ok(addressMapper.selectList(Wrappers.<Address>lambdaQuery()
                .eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getId)));
    }

    @PostMapping
    public Result<Address> create(@Valid @RequestBody AddressReq req) {
        Long userId = AuthContext.id();
        Long count = addressMapper.selectCount(Wrappers.<Address>lambdaQuery()
                .eq(Address::getUserId, userId));
        boolean makeDefault = (count == null || count == 0) || Integer.valueOf(1).equals(req.isDefault());
        if (makeDefault) {
            clearDefault(userId);
        }
        Address address = new Address();
        fill(address, req);
        address.setUserId(userId);
        address.setIsDefault(makeDefault ? 1 : 0);
        address.setCreatedAt(LocalDateTime.now());
        addressMapper.insert(address);
        return Result.ok(address);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AddressReq req) {
        Long userId = AuthContext.id();
        Address address = getOwned(userId, id);
        fill(address, req);
        if (Integer.valueOf(1).equals(req.isDefault())) {
            clearDefault(userId);
            address.setIsDefault(1);
        }
        addressMapper.updateById(address);
        return Result.ok();
    }

    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        Long userId = AuthContext.id();
        Address address = getOwned(userId, id);
        clearDefault(userId);
        address.setIsDefault(1);
        addressMapper.updateById(address);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id) {
        Long userId = AuthContext.id();
        getOwned(userId, id);
        addressMapper.deleteById(id);
        return Result.ok();
    }

    private void fill(Address address, AddressReq req) {
        address.setReceiver(req.receiver());
        address.setPhone(req.phone());
        address.setProvince(req.province());
        address.setCity(req.city());
        address.setDistrict(req.district());
        address.setDetail(req.detail());
    }

    private Address getOwned(Long userId, Long id) {
        Address address = addressMapper.selectById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("收货地址不存在");
        }
        return address;
    }

    private void clearDefault(Long userId) {
        addressMapper.update(null, Wrappers.<Address>lambdaUpdate()
                .eq(Address::getUserId, userId)
                .set(Address::getIsDefault, 0));
    }
}