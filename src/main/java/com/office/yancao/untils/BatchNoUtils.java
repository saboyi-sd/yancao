package com.office.yancao.untils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 批次号工具类（前缀可变）
 * 规则：[PREFIX][YY][MM][SEQ]
 * 示例：YZP2611000 / YLQ(CZ)2611000
 */
public final class BatchNoUtils {

    private static final Pattern BATCH_NO_PATTERN =
            Pattern.compile("^([A-Z0-9()\\-_]+?)(\\d{2})(0[1-9]|1[0-2])(\\d{3})$");

    private BatchNoUtils() {}

    /**
     * 批次号转 batchIndex
     */
    public static int toBatchIndex(String batchNo) {
        BatchInfo info = parse(batchNo);
        return info.getYear() * 1_00_000
                + info.getMonth() * 1_000
                + info.getSeq();
    }

    /**
     * 解析 + 校验
     */
    public static BatchInfo parse(String batchNo) {
        if (batchNo == null || batchNo.isEmpty()) {
            throw new IllegalArgumentException("批次号不能为空");
        }

        Matcher matcher = BATCH_NO_PATTERN.matcher(batchNo);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("批次号格式非法：" + batchNo);
        }

        String prefix = matcher.group(1);
        int year = Integer.parseInt(matcher.group(2));
        int month = Integer.parseInt(matcher.group(3));
        int seq = Integer.parseInt(matcher.group(4));

        return new BatchInfo(batchNo, prefix, year, month, seq);
    }

    /**
     * 批次信息
     */
    public static class BatchInfo {
        private final String batchNo;
        private final String prefix;
        private final int year;
        private final int month;
        private final int seq;

        public BatchInfo(String batchNo, String prefix, int year, int month, int seq) {
            this.batchNo = batchNo;
            this.prefix = prefix;
            this.year = year;
            this.month = month;
            this.seq = seq;
        }

        public String getBatchNo() {
            return batchNo;
        }

        public String getPrefix() {
            return prefix;
        }

        public int getYear() {
            return year;
        }

        public int getMonth() {
            return month;
        }

        public int getSeq() {
            return seq;
        }

        public int getBatchIndex() {
            return year * 100_000 + month * 1_000 + seq;
        }
    }
}
