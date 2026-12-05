package com.hr.model.dto.calc;

import com.hr.model.enums.ResignType;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 补偿计算的输入（只在 Java 内部传递，所以用 record）。
 *
 * @param avgMonthly    离职前 k 个月的平均月工资（含补贴与窗口内奖金）
 * @param windowMonths  平均工资的窗口月数 k
 * @param lastMonthPay  最后一个月的（月薪 + 补贴），用于代通知金
 * @param socialAvgWage 当地社平月工资
 */
public record SeveranceInput(LocalDate hireDate, LocalDate lastDay, ResignType type, BigDecimal avgMonthly,
                             int windowMonths, BigDecimal lastMonthPay, BigDecimal socialAvgWage) {
}
