package com.hr.model.dto.calc;

import com.hr.model.entity.JobLevel;
import com.hr.model.entity.MeritCell;
import java.math.BigDecimal;

/**
 * 调薪校验的输入（只在 Java 内部传递，所以用 record）。
 *
 * @param suggestion 建议区间；没有本轮评级时为 null
 */
public record AdjustCheck(BigDecimal oldBase, BigDecimal newBase, JobLevel oldLevel, JobLevel newLevel,
                          MeritCell suggestion, String reason) {
}
