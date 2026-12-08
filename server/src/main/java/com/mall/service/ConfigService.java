package com.mall.service;

import com.mall.common.BusinessException;
import com.mall.entity.MallConfig;
import com.mall.mapper.MallConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConfigService {

    public static final List<String> KEYS = List.of(
            "mallName", "servicePhone", "serviceHours", "aboutText",
            "freightAmount", "freeFreightThreshold", "orderTimeoutMinutes", "autoConfirmDays");

    private static final Set<String> EDITABLE = Set.copyOf(KEYS);

    private final MallConfigMapper configMapper;

    public Map<String, String> all() {
        Map<String, MallConfig> rows = configMapper.selectList(null).stream()
                .collect(Collectors.toMap(MallConfig::getConfigKey, Function.identity()));
        Map<String, String> result = new LinkedHashMap<>();
        for (String key : KEYS) {
            MallConfig row = rows.get(key);
            result.put(key, row == null ? "" : row.getConfigValue());
        }
        return result;
    }

    public String get(String key, String def) {
        MallConfig row = configMapper.selectById(key);
        return row == null || !StringUtils.hasText(row.getConfigValue()) ? def : row.getConfigValue();
    }

    public BigDecimal decimal(String key, BigDecimal def) {
        try {
            return new BigDecimal(get(key, def == null ? "0" : def.toPlainString()));
        } catch (NumberFormatException e) {
            return def == null ? BigDecimal.ZERO : def;
        }
    }

    public int integer(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public Map<String, Object> appConfig() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mallName", get("mallName", "云选商城"));
        result.put("servicePhone", get("servicePhone", ""));
        result.put("serviceHours", get("serviceHours", ""));
        result.put("aboutText", get("aboutText", ""));
        result.put("freightAmount", decimal("freightAmount", new BigDecimal("8")));
        result.put("freeFreightThreshold", decimal("freeFreightThreshold", new BigDecimal("99")));
        return result;
    }

    @Transactional
    public void update(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (!EDITABLE.contains(key)) {
                throw new BusinessException("不支持的配置项：" + key);
            }
            validate(key, value);
            MallConfig row = configMapper.selectById(key);
            if (row == null) {
                row = new MallConfig();
                row.setConfigKey(key);
                row.setConfigValue(value);
                configMapper.insert(row);
            } else {
                row.setConfigValue(value);
                configMapper.updateById(row);
            }
        }
    }

    private void validate(String key, String value) {
        switch (key) {
            case "mallName" -> {
                if (!StringUtils.hasText(value)) {
                    throw new BusinessException("商城名称不能为空");
                }
                if (value.length() > 30) {
                    throw new BusinessException("商城名称不能超过 30 个字符");
                }
            }
            case "servicePhone" -> {
                if (value.length() > 30) {
                    throw new BusinessException("客服电话不能超过 30 个字符");
                }
            }
            case "serviceHours", "aboutText" -> {
                if (value.length() > 200) {
                    throw new BusinessException("文本内容不能超过 200 个字符");
                }
            }
            case "freightAmount", "freeFreightThreshold" -> checkDecimal(value);
            case "orderTimeoutMinutes" -> checkInt(value, 1, 1440, "超时时长需在 1-1440 分钟之间");
            case "autoConfirmDays" -> checkInt(value, 1, 30, "自动收货天数需在 1-30 天之间");
            default -> {
            }
        }
    }

    private void checkDecimal(String value) {
        try {
            BigDecimal number = new BigDecimal(value);
            if (number.signum() < 0) {
                throw new BusinessException("金额需为非负数字");
            }
        } catch (NumberFormatException e) {
            throw new BusinessException("金额格式不正确");
        }
    }

    private void checkInt(String value, int min, int max, String message) {
        try {
            int number = Integer.parseInt(value);
            if (number < min || number > max) {
                throw new BusinessException(message);
            }
        } catch (NumberFormatException e) {
            throw new BusinessException(message);
        }
    }
}