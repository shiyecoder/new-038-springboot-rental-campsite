package com.yuntu.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 业务单号生成器。
 * 需求文档 4.1 约定业务编号单独成列（xxx_no），不对外暴露自增主键。
 * 规则：前缀 + 日期 + 4 位随机数，库上仍有唯一索引兜底。
 */
public final class NoGen {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private NoGen() {
    }

    private static String tail() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    /** 订单号 YT202611010001 */
    public static String order() {
        return "YT" + LocalDate.now().format(YMD) + tail();
    }

    /** 桩位使用单号 PU202611010001 */
    public static String usage() {
        return "PU" + LocalDate.now().format(YMD) + tail();
    }

    /** 违章编号 VW202611010001 */
    public static String violation() {
        return "VW" + LocalDate.now().format(YMD) + tail();
    }

    /** 通用流水号（文件、日志等） */
    public static String flow(String prefix) {
        return prefix + LocalDateTime.now().format(FULL) + tail();
    }
}
