CREATE TABLE IF NOT EXISTS department (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(60) NOT NULL UNIQUE,
 parent_id BIGINT, FOREIGN KEY (parent_id) REFERENCES department(id)
);
CREATE TABLE IF NOT EXISTS employee (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(32) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL, name VARCHAR(32) NOT NULL,
 dept_id BIGINT NOT NULL, job VARCHAR(60) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 version INT NOT NULL DEFAULT 0, FOREIGN KEY (dept_id) REFERENCES department(id)
);
CREATE TABLE IF NOT EXISTS oa_role (code VARCHAR(24) PRIMARY KEY, name VARCHAR(30) NOT NULL);
CREATE TABLE IF NOT EXISTS employee_role (
 user_id BIGINT PRIMARY KEY, role_code VARCHAR(24) NOT NULL,
 FOREIGN KEY (user_id) REFERENCES employee(id), FOREIGN KEY (role_code) REFERENCES oa_role(code)
);
CREATE TABLE IF NOT EXISTS permission (code VARCHAR(40) PRIMARY KEY);
CREATE TABLE IF NOT EXISTS role_permission (
 role_code VARCHAR(24), permission_code VARCHAR(40), PRIMARY KEY(role_code, permission_code),
 FOREIGN KEY (role_code) REFERENCES oa_role(code), FOREIGN KEY (permission_code) REFERENCES permission(code)
);
CREATE TABLE IF NOT EXISTS oa_request (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, applicant_id BIGINT NOT NULL, dept_id BIGINT NOT NULL,
 kind VARCHAR(12) NOT NULL, category VARCHAR(24) NOT NULL, reason VARCHAR(800) NOT NULL,
 start_date DATE, end_date DATE, amount DECIMAL(12,2), status VARCHAR(16) NOT NULL,
 created_at DATETIME NOT NULL, FOREIGN KEY (applicant_id) REFERENCES employee(id),
 FOREIGN KEY (dept_id) REFERENCES department(id), INDEX (dept_id,status,created_at), INDEX (applicant_id,created_at)
);
CREATE TABLE IF NOT EXISTS request_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, request_id BIGINT NOT NULL, actor_id BIGINT NOT NULL,
 actor_name VARCHAR(32) NOT NULL, action VARCHAR(16) NOT NULL, note VARCHAR(500) NOT NULL, happened_at DATETIME NOT NULL,
 FOREIGN KEY (request_id) REFERENCES oa_request(id), FOREIGN KEY (actor_id) REFERENCES employee(id)
);
CREATE TABLE IF NOT EXISTS notice (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(100) NOT NULL, body TEXT NOT NULL, category VARCHAR(20) NOT NULL,
 author_id BIGINT NOT NULL, created_at DATETIME NOT NULL, pinned BOOLEAN NOT NULL,
 FOREIGN KEY (author_id) REFERENCES employee(id)
);
CREATE TABLE IF NOT EXISTS notice_read (
 user_id BIGINT, notice_id BIGINT, PRIMARY KEY(user_id,notice_id),
 FOREIGN KEY (user_id) REFERENCES employee(id), FOREIGN KEY (notice_id) REFERENCES notice(id) ON DELETE CASCADE
);
