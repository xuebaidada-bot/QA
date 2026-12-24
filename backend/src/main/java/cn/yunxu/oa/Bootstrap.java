package cn.yunxu.oa;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Component
class Bootstrap implements ApplicationRunner {
    final JdbcTemplate db;
    final Security security;
    final String initial;
    Bootstrap(JdbcTemplate db,Security security,@Value("${oa.initial-password}") String initial) {
        this.db=db; this.security=security; this.initial=initial;
    }

    @Transactional
    public void run(ApplicationArguments args) {
        if (db.queryForObject("SELECT COUNT(*) FROM employee",Long.class)>0) return;
        String hash=security.encoder.encode(security.demo ? "Yunxu@2026" : Check.password(initial));
        db.update("INSERT INTO oa_role VALUES ('EMPLOYEE','员工'),('MANAGER','主管'),('ADMIN','管理员')");
        for (String code : List.of("org:read","form:read","form:create","notice:read","staff:read","form:review",
                                   "org:manage","staff:manage","notice:manage","scope:all")) {
            db.update("INSERT INTO permission VALUES(?)",code);
            db.update("INSERT INTO role_permission VALUES('ADMIN',?)",code);
            if (code.endsWith(":manage") || code.equals("scope:all")) continue;
            db.update("INSERT INTO role_permission VALUES('MANAGER',?)",code);
            if (!code.equals("staff:read") && !code.equals("form:review"))
                db.update("INSERT INTO role_permission VALUES('EMPLOYEE',?)",code);
        }
        db.update("INSERT INTO department VALUES(1,?,NULL)",security.demo?"智企云":"公司总部");
        person(1,"admin",security.demo?"林知远":"管理员",1,"系统管理员","ADMIN",hash);
        if (!security.demo) return;
        db.update("INSERT INTO department VALUES(2,'产品研发部',1),(3,'市场运营部',1),(4,'人力资源部',1),(5,'财务部',1),(6,'设计部',1)");
        person(2,"manager","沈清和",2,"研发主管","MANAGER",hash);
        person(3,"employee","陈思远",2,"前端工程师","EMPLOYEE",hash);
        person(4,"zhou","周雨桐",3,"品牌运营","EMPLOYEE",hash);
        person(5,"xu","徐一鸣",2,"产品经理","EMPLOYEE",hash);
        person(6,"lu","陆瑶",4,"人事主管","MANAGER",hash);
        person(7,"wang","王浩然",5,"会计","EMPLOYEE",hash);
        person(8,"su","苏晓彤",6,"视觉设计师","EMPLOYEE",hash);
        person(9,"li","李明轩",3,"客户经理","EMPLOYEE",hash);
        person(10,"zhang","张可欣",2,"测试工程师","EMPLOYEE",hash);
        person(11,"office","顾安",1,"行政管理员","ADMIN",hash);
        var time=Check.now();
        String[][] items={
            {"3","年假","家人出行，项目交接已完成"},
            {"4","差旅费","上海客户拜访往返高铁及住宿","1280.00"},
            {"5","事假","办理个人证件"},
            {"8","办公费","购买设计部打印耗材","356.50"},
            {"9","招待费","合作伙伴来访接待","680.00"},
            {"10","调休","版本发布加班调休"},
            {"2","交通费","园区调研往返交通","96.50"},
            {"7","病假","门诊复查"},
            {"1","差旅费","深圳分公司系统培训","1680.00"},
            {"3","交通费","外出参加技术交流会","120.00"},
            {"4","年假","年假安排"},
            {"5","办公费","会议室白板笔采购","80.00"},
            {"1","年假","年末休假"},
            {"1","办公费","入职设备补充","460.00"},
            {"8","调休","周末活动调休"},
            {"9","差旅费","杭州项目驻场","2350.00"},
            {"3","事假","家庭事务"}
        };
        for (int i=0;i<items.length;i++) {
            String[] row=items[i];
            int actor=Integer.parseInt(row[0]);
            boolean leave=row.length==3;
            var created=time.minusHours(i*4L+1);
            var start=time.toLocalDate().plusDays(i+1);
            String status=i<9?"PENDING":i%3==1?"REJECTED":"APPROVED";
            db.update("""
                INSERT INTO oa_request(id,applicant_id,dept_id,kind,category,reason,start_date,end_date,amount,status,created_at)
                SELECT ?,id,dept_id,?,?,?,?,?,?,?,? FROM employee WHERE id=?
                """,i+1,leave?"LEAVE":"EXPENSE",row[1],row[2],leave?start:null,leave?start.plusDays(i%3+1):null,
                leave?null:row[3],status,created,actor);
            log(i+1,actor,"SUBMITTED","",created);
            if (i>=9) log(i+1,actor==1?11:1,status,status.equals("REJECTED")?"请补充详细说明后重新提交":"同意",created.plusHours(2));
        }
        String[][] news={
            {"重要通知","关于年度工作总结及计划提交的通知","请各部门在本月最后一个工作日前提交年度工作总结及下一年度工作计划，统一交至人力资源部汇总。"},
            {"行政通知","办公区域用电及安全检查提醒","本周五下班后将开展用电检查，请离开工位前关闭非必要电源，妥善保管个人物品。"},
            {"员工活动","冬日暖心下午茶活动邀请","本周三下午三点，欢迎大家来到一楼共享空间，品尝热饮和甜点，交流近期的收获。"},
            {"财务通知","本月费用报销截止时间提醒","请于本月 25 日前完成报销申请，填明费用用途和金额，并将发票交至财务部。"},
            {"系统维护","协同办公平台例行维护公告","本周六 22:00 至 23:00 进行例行维护，请提前保存工作内容。"},
            {"培训通知","新员工入职培训安排","下周一上午九点，请新同事携带电脑前往三楼第一会议室参加入职培训。"}
        };
        for (int i=0;i<news.length;i++)
            db.update("INSERT INTO notice(title,body,category,author_id,created_at,pinned) VALUES(?,?,?,?,?,?)",
                      news[i][1],news[i][2],news[i][0],i==3?7:i==4?1:6,time.minusDays(i).minusHours(1),i==0);
    }
    void person(int id,String account,String name,int dept,String job,String role,String hash) {
        db.update("INSERT INTO employee(id,username,name,dept_id,job,password_hash) VALUES(?,?,?,?,?,?)",id,account,name,dept,job,hash);
        db.update("INSERT INTO employee_role VALUES(?,?)",id,role);
    }
    void log(int id,int actor,String action,String note,LocalDateTime at) {
        db.update("INSERT INTO request_event(request_id,actor_id,actor_name,action,note,happened_at) SELECT ?,id,name,?,?,? FROM employee WHERE id=?",
                  id,action,note,at,actor);
    }
}

