package cn.yunxu.oa;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OfficeIT {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Security security;
    String admin,manager,employee;

    @BeforeEach void login() throws Exception {
        assertTrue(security.demo,"Use a local demo instance");
        admin=token("admin");
        manager=token("manager");
        employee=token("employee");
    }

    String token(String account) throws Exception {
        return call(null,"/login",Map.of("username",account,"password","Yunxu@2026"),200).get("token").asText();
    }
    JsonNode call(String token,String path,Object data,int expected) throws Exception {
        var req = data==null ? MockMvcRequestBuilders.get("/api"+path) : MockMvcRequestBuilders.post("/api"+path)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(data));
        if(token!=null) req.header("Authorization","Bearer "+token);
        var response=mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse();
        return json.readTree(response.getContentAsByteArray());
    }

    @Test void leaveAndRejection() throws Exception {
        var leave=Map.of("kind","LEAVE","category","年假","reason","家庭出行","startDate","2027-02-01","endDate","2027-02-02");
        long id=call(employee,"/forms",leave,200).get("id").asLong();
        var path="/forms/"+id;
        var reject=Map.of("action","REJECTED","note","请补充交接信息");
        call(employee,path+"/decision",reject,403);
        call(manager,path+"/decision",Map.of("action","REJECTED"),400);
        call(manager,path+"/decision",reject,200);
        call(admin,path+"/decision",Map.of("action","APPROVED"),409);
        JsonNode history=call(employee,path+"/events",null,200);
        assertEquals(2,history.size());
        assertEquals("REJECTED",history.get(1).get("action").asText());
        assertEquals("请补充交接信息",history.get(1).get("note").asText());
        call(employee,"/forms",Map.of("kind","LEAVE","category","事假","reason","请假",
              "startDate","2027-02-05","endDate","2027-02-01"),400);
    }

    @Test void expenseScope() throws Exception {
        var req=Map.of("kind","EXPENSE","category","交通费","reason","出差","amount",98.75);
        var approve=Map.of("action","APPROVED");
        long id=call(admin,"/forms",req,200).get("id").asLong();
        var path="/forms/"+id;
        call(admin,path+"/decision",approve,403);
        call(employee,path+"/events",null,404);
        call(manager,path+"/decision",approve,404);
        for(JsonNode row:call(manager,"/forms",null,200)) assertNotEquals(id,row.get("id").asLong());
        long deptId=call(manager,"/forms",req,200).get("id").asLong();
        call(manager,"/forms/"+deptId+"/decision",approve,403);
        call(admin,"/forms/"+deptId+"/decision",approve,200);
        assertEquals("APPROVED",call(manager,"/forms/"+deptId+"/events",null,200).get(1).get("action").asText());
        call(employee,"/forms",Map.of("kind","EXPENSE","category","办公费","amount",-5,"reason","出差"),400);
    }

    @Test void directoryAndRoles() throws Exception {
        call(employee,"/employees",null,403);
        call(manager,"/employees",Map.of(),403);
        call(admin,"/departments/1",Map.of("name","总部","parentId",2),400);
        call(admin,"/departments",Map.of("name","集成测试部","parentId",1),200);
        var departments=call(admin,"/departments",null,200);
        long dept=departments.get(departments.size()-1).get("id").asLong();
        var profile=new HashMap<String,Object>(Map.of("username","test_it","password","Yunxu@2026","name","测试员工",
                "deptId",dept,"job","工程师","role","EMPLOYEE","active",true));
        call(admin,"/employees",profile,200);
        String newToken=token("test_it");
        long userId=call(newToken,"/me",null,200).get("id").asLong();
        profile.put("active",false);
        profile.remove("password");
        call(admin,"/employees/"+userId,profile,200);
        call(newToken,"/me",null,401);
        for(JsonNode row:call(manager,"/employees",null,200)) assertEquals(2,row.get("deptId").asInt());
    }

    @Test void noticeAndLogout() throws Exception {
        call(null,"/forms",null,401);
        var news=Map.of("category","行政通知","title","测试公告","body","正文","pinned",true);
        call(employee,"/notices",news,403);
        call(admin,"/notices",news,200);
        var first=call(employee,"/notices",null,200).get(0);
        assertEquals("测试公告",first.get("title").asText());
        call(employee,"/notices/"+first.get("id").asLong()+"/read",Map.of(),200);
        assertFalse(call(employee,"/notices",null,200).get(0).get("seen").isNull());
        assertTrue(call(manager,"/notices",null,200).get(0).get("seen").isNull());
        call(employee,"/logout",Map.of(),200);
        call(employee,"/me",null,401);
    }
}
