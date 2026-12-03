package com.office.yancao.mapper.admin;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AttendanceMapperXmlTest {

    @Test
    public void attendanceMapperXmlFilesAreValid() {
        Configuration configuration = new Configuration();
        String[] resources = {
                "mapper/admin/AttendanceAccessMapper.xml",
                "mapper/admin/AttendanceDayMapper.xml",
                "mapper/admin/AttendanceEventMapper.xml",
                "mapper/admin/AttendanceMonthSummaryMapper.xml"
        };
        for (String resource : resources) {
            InputStream input = Thread.currentThread()
                    .getContextClassLoader()
                    .getResourceAsStream(resource);
            assertNotNull(input, resource);
            new XMLMapperBuilder(input, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }
}
