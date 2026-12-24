package cn.yunxu.oa;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.util.*;
import static cn.yunxu.oa.Check.*;

@RestController
@RequestMapping("/api/notices")
class Notices {
    final JdbcTemplate db;
    Notices(JdbcTemplate db) { this.db=db; }
    record Publication(String title,String body,String category,boolean pinned) {}

    @GetMapping
    List<Map<String,Object>> all(@AuthenticationPrincipal User u) {
        u.require("notice:read");
        return db.queryForList("""
            SELECT n.id,n.title,n.body,n.category,n.pinned,e.name author,d.name department,
            DATE_FORMAT(n.created_at,'%Y-%m-%d %H:%i') createdAt,r.user_id seen
            FROM notice n JOIN employee e ON n.author_id=e.id JOIN department d ON e.dept_id=d.id
            LEFT JOIN notice_read r ON r.notice_id=n.id AND r.user_id=?
            ORDER BY n.pinned DESC,n.created_at DESC,n.id DESC
            """,u.id());
    }
    @PostMapping
    void publish(@AuthenticationPrincipal User u,@RequestBody Publication p) {
        u.require("notice:manage");
        db.update("INSERT INTO notice(title,body,category,author_id,created_at,pinned) VALUES(?,?,?,?,?,?)",
                text(p.title(),100,"公告标题"),text(p.body(),10000,"公告正文"),text(p.category(),20,"公告类型"),u.id(),now(),p.pinned());
    }
    @PostMapping("/{id}/read")
    void read(@AuthenticationPrincipal User u,@PathVariable long id) {
        u.require("notice:read");
        db.update("INSERT IGNORE INTO notice_read VALUES(?,?)",u.id(),id);
    }
    @DeleteMapping("/{id}")
    void delete(@AuthenticationPrincipal User u,@PathVariable long id) {
        u.require("notice:manage");
        that(db.update("DELETE FROM notice WHERE id=?",id)==1,"公告已撤下");
    }
}
