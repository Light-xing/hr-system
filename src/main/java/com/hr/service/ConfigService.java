package com.hr.service;

import com.hr.dao.SysConfigDao;
import com.hr.dao.support.Db;
import com.hr.model.enums.Bucket;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * sys_config 的内存缓存与带类型的 getter。系统没有配置管理页面，
 * 改配置时直接执行 SQL，然后调用 {@link #reload()}（或重启应用）。
 */
public class ConfigService {
    private static final Logger LOG = Logger.getLogger(ConfigService.class.getName());

    private final SysConfigDao dao;
    private volatile Map<String, String> cache = Map.of();

    public ConfigService(SysConfigDao dao) {
        this.dao = dao;
    }

    public void reload() {
        cache = Map.copyOf(Db.read(dao::findAll));
    }

    private Map<String, String> data() {
        if (cache.isEmpty()) {
            try {
                reload();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "读取 sys_config 失败，暂用默认值", e);
            }
        }
        return cache;
    }

    public String get(String key, String def) {
        String v = data().get(key);
        return v == null || v.isBlank() ? def : v.strip();
    }

    public BigDecimal decimal(String key, String def) {
        try {
            return new BigDecimal(get(key, def));
        } catch (NumberFormatException e) {
            LOG.warning("sys_config." + key + " 不是数字，使用默认值 " + def);
            return new BigDecimal(def);
        }
    }

    public String companyName() {
        return get("company_name", "星河科技有限公司");
    }

    public BigDecimal socialAvgWage() {
        return decimal("social_avg_wage", "12000.00");
    }

    public BigDecimal budgetRatio() {
        return decimal("budget_ratio", "0.08");
    }

    public BigDecimal bonusBaseMonths() {
        return decimal("bonus_base_months", "3");
    }

    public Map<Bucket, BigDecimal> targetDistribution() {
        Map<Bucket, BigDecimal> m = new EnumMap<>(Bucket.class);
        m.put(Bucket.HIGH, decimal("dist_target_high", "0.20"));
        m.put(Bucket.MID, decimal("dist_target_mid", "0.70"));
        m.put(Bucket.LOW, decimal("dist_target_low", "0.10"));
        return m;
    }

    public BigDecimal tolerance() {
        return decimal("dist_tolerance", "0.05");
    }

    public BigDecimal stockPrice() {
        return decimal("stock_price", "120.00");
    }

    public int vestYears() {
        return decimal("vest_years", "4").intValue();
    }
}
