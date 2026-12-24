package cn.yunxu.oa;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static cn.yunxu.oa.Check.*;

@RestController
@RequestMapping("/api")
class Directory {
    private final JdbcTemplate db;
    private final EmployeeMapper employees;
    private final Security security;
    Directory(JdbcTemplate db,EmployeeMapper employees,Security security) {
        this.db=db; this.employees=employees; this.security=security;
    }
    record Department(String name, Long parentId) {}
    record Profile(String username,String password,String name,long deptId,String job,String role,boolean active) {}

    @GetMapping("/departments")
    List<Map<String,Object>> departments(@AuthenticationPrincipal User u) {
        u.require("org:read");
        return db.queryForList("""
            SELECT d.id,d.name,d.parent_id parentId,COUNT(e.id) members FROM department d
            LEFT JOIN employee e ON d.id=e.dept_id AND e.active=1 GROUP BY d.id ORDER BY d.id
            """);
    }

    @PostMapping({"/departments","/departments/{id}"})
    @Transactional
    void saveDepartment(@AuthenticationPrincipal User u,@PathVariable(required=false) Long id,@RequestBody Department input) {
        u.require("org:manage");
        Map<Long,Long> parents=new HashMap<>();
        db.query("SELECT id,parent_id FROM department FOR UPDATE",rs -> {
            parents.put(rs.getLong(1),rs.getObject(2,Long.class));
        });
        String name=text(input.name(),60,"部门名称");
        for (Long p=input.parentId();p!=null;p=parents.get(p))
            that(parents.containsKey(p) && !p.equals(id),"上级部门无效或产生循环");
        if (id==null) db.update("INSERT INTO department(name,parent_id) VALUES(?,?)",name,input.parentId());
        else {
            that(parents.containsKey(id),"部门不存在");
            db.update("UPDATE department SET name=?,parent_id=? WHERE id=?",name,input.parentId(),id);
        }
    }

    @DeleteMapping("/departments/{id}")
    void remove(@AuthenticationPrincipal User u,@PathVariable long id) {
        u.require("org:manage");
        that(db.update("DELETE FROM department WHERE id=?",id)==1,"部门不存在");
    }

    @GetMapping("/employees")
    List<Map<String,Object>> people(@AuthenticationPrincipal User u) {
        u.require("staff:read");
        String query="""
            SELECT e.id,e.name,e.job,e.username,e.dept_id deptId,e.active,d.name department,r.code role,r.name roleName
            FROM employee e JOIN department d ON d.id=e.dept_id JOIN employee_role er ON er.user_id=e.id
            JOIN oa_role r ON r.code=er.role_code
            """;
        return u.can("scope:all") ? db.queryForList(query+" ORDER BY e.id DESC") :
               db.queryForList(query+" WHERE e.dept_id=? ORDER BY e.id DESC",u.deptId());
    }

    @PostMapping({"/employees","/employees/{id}"})
    @Transactional
    void save(@AuthenticationPrincipal User u,@PathVariable(required=false) Long id,@RequestBody Profile p) {
        u.require("staff:manage");
        that(id==null || id!=u.id(),"不能在员工管理中修改自己");
        that(p.role()!=null && List.of("ADMIN","MANAGER","EMPLOYEE").contains(p.role()),"角色无效");
        Employee e=new Employee();
        e.name=text(p.name(),32,"姓名");
        e.job=text(p.job(),60,"职位");
        e.username=text(p.username(),32,"账号");
        that(e.username.matches("[A-Za-z0-9_.-]{3,32}"),"账号为 3 至 32 位字母、数字或 _ . -");
        e.active=p.active();
        e.deptId=p.deptId();
        if (id==null || (p.password()!=null && !p.password().isEmpty())) e.passwordHash=security.encoder.encode(password(p.password()));
        if (id==null) {
            employees.insert(e);
            db.update("INSERT INTO employee_role VALUES(?,?)",e.id,p.role());
        } else {
            e.id=id;
            that(employees.updateById(e)==1,"账号不存在");
            db.update("UPDATE employee SET version=version+1 WHERE id=?",id);
            db.update("UPDATE employee_role SET role_code=? WHERE user_id=?",p.role(),id);
        }
    }
}
