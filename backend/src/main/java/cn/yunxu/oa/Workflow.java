package cn.yunxu.oa;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import static cn.yunxu.oa.Check.*;

@RestController
@RequestMapping("/api/forms")
class Workflow {
    private final FormMapper forms;
    private final JdbcTemplate db;
    Workflow(FormMapper forms,JdbcTemplate db) { this.forms=forms; this.db=db; }

    record Submission(String kind,String category,String reason,LocalDate startDate,LocalDate endDate,BigDecimal amount) {}
    record Decision(String action,String note) {}

    @PostMapping
    @Transactional
    Map<String,Long> submit(@AuthenticationPrincipal User u,@RequestBody Submission input) {
        u.require("form:create");
        Form f = new Form();
        f.applicantId=u.id();
        f.deptId=u.deptId();
        f.reason=text(input.reason(),800,"申请事由");
        f.kind=input.kind();
        f.category=text(input.category(),24,"申请类别");
        if ("LEAVE".equals(f.kind)) {
            that(List.of("年假","事假","病假","调休","婚假","其他").contains(f.category),"请选择假期类型");
            f.startDate=input.startDate();
            f.endDate=input.endDate();
            that(f.startDate!=null && f.endDate!=null && !f.endDate.isBefore(f.startDate) &&
                 f.startDate.getYear()>=1000 && f.endDate.getYear()<=9999,"请检查请假日期");
        } else {
            that("EXPENSE".equals(f.kind) && List.of("差旅费","交通费","办公费","招待费","其他").contains(f.category),"请选择费用类型");
            f.amount=input.amount();
            that(f.amount!=null && f.amount.signum()>0 && f.amount.scale()<=2 &&
                 f.amount.compareTo(new BigDecimal("9999999999.99"))<=0,"请输入有效的报销金额，最多两位小数");
        }
        f.createdAt=now();
        f.status="PENDING";
        forms.insert(f);
        event(f.id,u,"SUBMITTED","");
        return Map.of("id",f.id);
    }

    private void event(long id,User u,String action,String note) {
        db.update("INSERT INTO request_event(request_id,actor_id,actor_name,action,note,happened_at) VALUES(?,?,?,?,?,?)",
                id,u.id(),u.name(),action,note,now());
    }

    @GetMapping
    List<Map<String,Object>> list(@AuthenticationPrincipal User u) {
        u.require("form:read");
        String where = "f.applicant_id=?";
        List<Object> args = new ArrayList<>();
        args.add(u.id());
        if (u.can("form:review")) {
            if (u.can("scope:all")) where+=" OR 1=1";
            else { where+=" OR f.dept_id=?"; args.add(u.deptId()); }
        }
        return db.queryForList("""
            SELECT f.id,f.applicant_id applicantId,f.dept_id deptId,e.name applicant,d.name department,
            f.kind,f.category,f.reason,f.start_date startDate,f.end_date endDate,f.amount,f.status,
            DATE_FORMAT(f.created_at,'%Y-%m-%d %H:%i') createdAt,
            (SELECT actor_id FROM request_event v WHERE v.request_id=f.id AND v.action<>'SUBMITTED' LIMIT 1) reviewerId
            FROM oa_request f JOIN employee e ON e.id=f.applicant_id JOIN department d ON d.id=f.dept_id
            WHERE """ + " " + where + " ORDER BY f.created_at DESC,f.id DESC",args.toArray());
    }

    private Form accessible(User u,long id) {
        u.require("form:read");
        Form f=forms.selectById(id);
        if (f==null || (f.applicantId!=u.id() && !(u.can("form:review") && (u.can("scope:all") || f.deptId==u.deptId()))))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"单据不存在或无权访问");
        return f;
    }

    @GetMapping("/{id}/events")
    List<Map<String,Object>> events(@AuthenticationPrincipal User u,@PathVariable long id) {
        accessible(u,id);
        return db.queryForList("""
            SELECT actor_name actor,action,note,DATE_FORMAT(happened_at,'%Y-%m-%d %H:%i') happenedAt
            FROM request_event WHERE request_id=? ORDER BY id
            """,id);
    }

    @PostMapping("/{id}/decision")
    @Transactional
    void review(@AuthenticationPrincipal User u,@PathVariable long id,@RequestBody Decision decision) {
        u.require("form:review");
        Form f=accessible(u,id);
        if (f.applicantId==u.id()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"不能审批自己的申请");
        String action=decision.action();
        that("APPROVED".equals(action) || "REJECTED".equals(action),"审批操作无效");
        String note=Objects.toString(decision.note(),"").trim();
        that(note.length()<=500 && (!"REJECTED".equals(action) || !note.isEmpty()),"驳回必须填写原因，意见最多 500 字");
        int changed=db.update("UPDATE oa_request SET status=? WHERE id=? AND status='PENDING'",action,id);
        if (changed!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"该申请已处理，请刷新列表");
        event(id,u,action,note);
    }
}
