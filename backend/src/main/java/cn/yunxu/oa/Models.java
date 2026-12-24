package cn.yunxu.oa;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

@TableName("oa_request")
class Form {
    @TableId(type = IdType.AUTO) public Long id;
    public Long applicantId, deptId;
    public String kind, category, reason, status;
    public LocalDate startDate, endDate;
    public BigDecimal amount;
    public LocalDateTime createdAt;
}

@TableName("employee")
class Employee {
    @TableId(type = IdType.AUTO) public Long id;
    public String username, name, passwordHash, job;
    public Long deptId;
    public Boolean active;
    public Integer version;
}

@Mapper interface EmployeeMapper extends BaseMapper<Employee> {}
@Mapper interface FormMapper extends BaseMapper<Form> {}

record User(long id, String name, long deptId, String department, String job,
            String role, String roleName, int version, List<String> permissions) {
    boolean can(String code) { return permissions.contains(code); }
    void require(String code) {
        if (!can(code)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有操作权限");
    }
}

class Check {
    static void that(boolean ok, String msg) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
    static String text(String value, int max, String label) {
        that(value != null && !value.isBlank() && value.length() <= max, label + "不能为空且不能超过" + max + "字");
        return value.trim();
    }
    static String password(String value) {
        that(value != null && value.trim().length() >= 8 && value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
             "密码至少 8 位，最多 72 字节");
        return value;
    }
    static LocalDateTime now() { return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withNano(0); }
}
