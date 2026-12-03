package com.office.yancao.untils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class BatchNoUtilsTest {

    @Test
    public void parsesStandardBatchNumber() {
        BatchNoUtils.BatchInfo info = BatchNoUtils.parse("YZP2611000");

        assertEquals("YZP", info.getPrefix());
        assertEquals(26, info.getYear());
        assertEquals(11, info.getMonth());
        assertEquals(0, info.getSeq());
        assertEquals(2611000, info.getBatchIndex());
    }

    @Test
    public void parsesBatchPrefixWithParentheses() {
        BatchNoUtils.BatchInfo info = BatchNoUtils.parse("YLQ(CZ)2611001");

        assertEquals("YLQ(CZ)", info.getPrefix());
        assertEquals(26, info.getYear());
        assertEquals(11, info.getMonth());
        assertEquals(1, info.getSeq());
    }

    @Test
    public void rejectsIncompleteBatchNumber() {
        assertThrows(IllegalArgumentException.class, () -> BatchNoUtils.parse("YLQ(CZ)"));
    }

    @Test
    public void rejectsInvalidMonth() {
        assertThrows(IllegalArgumentException.class, () -> BatchNoUtils.parse("YLQ(CZ)2613000"));
    }
}
