package com.erp.employee_service.util;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class EmployeeIdGenerator {

    private final JdbcTemplate jdbc;

    public EmployeeIdGenerator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // return numeric nextval
    public Long nextSeq() {
        return jdbc.queryForObject("SELECT nextval('employee_seq')", Long.class);
    }

    // convenience: formatted id
    public String nextId() {
        Long seq = nextSeq();
        return String.format("EMP%03d", seq);
    }
}
