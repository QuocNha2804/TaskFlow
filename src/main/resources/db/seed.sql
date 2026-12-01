-- Run once on a fresh schema. Demo only. Password for all three accounts: TaskFlow@123
USE taskflow;
START TRANSACTION;
INSERT INTO users(id,username,email,password_hash,full_name,avatar_color) VALUES
(1,'demo','demo@taskflow.local','$2a$12$KPoJzOiLMjQ3VuJjovH8AOjIYptVbBaqJq1K3lozg0fpczb6YY3Me','Nguyễn Minh Anh','#6366f1'),
(2,'linh','linh@taskflow.local','$2a$12$KPoJzOiLMjQ3VuJjovH8AOjIYptVbBaqJq1K3lozg0fpczb6YY3Me','Trần Thùy Linh','#ec4899'),
(3,'nam','nam@taskflow.local','$2a$12$KPoJzOiLMjQ3VuJjovH8AOjIYptVbBaqJq1K3lozg0fpczb6YY3Me','Lê Hoàng Nam','#14b8a6');
INSERT INTO projects(id,name,description,color,icon,start_date,end_date,owner_id) VALUES
(1,'TaskFlow Desktop','Xây dựng ứng dụng quản lý công việc JavaFX.','#6366f1','◈',CURRENT_DATE-INTERVAL 14 DAY,CURRENT_DATE+INTERVAL 30 DAY,1),
(2,'Website Portfolio','Thiết kế và phát triển portfolio cá nhân.','#14b8a6','▦',CURRENT_DATE-INTERVAL 7 DAY,CURRENT_DATE+INTERVAL 21 DAY,1);
INSERT INTO project_members(project_id,user_id,role) VALUES (1,1,'OWNER'),(1,2,'MEMBER'),(1,3,'MEMBER'),(2,1,'OWNER'),(2,2,'MEMBER');
INSERT INTO board_columns(id,project_id,name,position,wip_limit,is_done_column) VALUES
(1,1,'To Do',0,0,FALSE),(2,1,'In Progress',1,4,FALSE),(3,1,'Done',2,0,TRUE),
(4,2,'To Do',0,0,FALSE),(5,2,'In Progress',1,3,FALSE),(6,2,'Done',2,0,TRUE);
INSERT INTO tasks(id,project_id,column_id,title,description,priority,position,deadline,assignee_id,created_by,created_at,completed_at) VALUES
(1,1,1,'Thiết kế màn hình đăng nhập','Validate form realtime và remember me.','HIGH',0,CURRENT_TIMESTAMP+INTERVAL 4 HOUR,2,1,CURRENT_TIMESTAMP-INTERVAL 7 DAY,NULL),
(2,1,1,'Viết tài liệu hướng dẫn','Bổ sung README và sơ đồ ERD.','MEDIUM',1,CURRENT_TIMESTAMP+INTERVAL 3 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 6 DAY,NULL),
(3,1,1,'Kiểm thử phân quyền','Owner / Member và các trường hợp truy cập trái phép.','URGENT',2,CURRENT_TIMESTAMP-INTERVAL 1 DAY,3,1,CURRENT_TIMESTAMP-INTERVAL 5 DAY,NULL),
(4,1,2,'Xây dựng Kanban kéo thả','Lưu thứ tự và completed_at đúng khi chuyển cột.','HIGH',0,CURRENT_TIMESTAMP+INTERVAL 8 HOUR,1,1,CURRENT_TIMESTAMP-INTERVAL 5 DAY,NULL),
(5,1,2,'Thiết kế giao diện Dark','Áp dụng AtlantaFX Primer Dark.','MEDIUM',1,CURRENT_TIMESTAMP+INTERVAL 2 DAY,2,1,CURRENT_TIMESTAMP-INTERVAL 4 DAY,NULL),
(6,1,2,'Tích hợp nhắc deadline','ScheduledExecutorService và chống spam.','HIGH',2,CURRENT_TIMESTAMP-INTERVAL 3 HOUR,3,1,CURRENT_TIMESTAMP-INTERVAL 3 DAY,NULL),
(7,1,3,'Khởi tạo Maven','Cấu hình Java 21 và JavaFX.','LOW',0,CURRENT_TIMESTAMP-INTERVAL 3 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 10 DAY,CURRENT_TIMESTAMP-INTERVAL 4 DAY),
(8,1,3,'Thiết kế database','Schema MariaDB có đầy đủ khóa ngoại.','HIGH',1,CURRENT_TIMESTAMP-INTERVAL 1 DAY,3,1,CURRENT_TIMESTAMP-INTERVAL 8 DAY,CURRENT_TIMESTAMP-INTERVAL 2 DAY),
(9,1,3,'Phác thảo kiến trúc','Phân lớp Controller / Service / DAO.','MEDIUM',2,CURRENT_TIMESTAMP+INTERVAL 1 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 6 DAY,CURRENT_TIMESTAMP),
(10,2,4,'Viết nội dung giới thiệu','Tiểu sử và mục tiêu nghề nghiệp.','MEDIUM',0,CURRENT_TIMESTAMP+INTERVAL 1 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 3 DAY,NULL),
(11,2,4,'Tối ưu SEO','Metadata, semantic HTML và sitemap.','LOW',1,CURRENT_TIMESTAMP+INTERVAL 7 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 3 DAY,NULL),
(12,2,5,'Thiết kế trang dự án','Card dự án và ảnh cover.','HIGH',0,CURRENT_TIMESTAMP+INTERVAL 12 HOUR,2,1,CURRENT_TIMESTAMP-INTERVAL 3 DAY,NULL),
(13,2,5,'Responsive mobile','Kiểm tra breakpoint và navigation.','URGENT',1,CURRENT_TIMESTAMP-INTERVAL 2 DAY,2,1,CURRENT_TIMESTAMP-INTERVAL 4 DAY,NULL),
(14,2,6,'Chọn bảng màu','Indigo, mint và neutral.','LOW',0,CURRENT_TIMESTAMP-INTERVAL 1 DAY,2,1,CURRENT_TIMESTAMP-INTERVAL 5 DAY,CURRENT_TIMESTAMP-INTERVAL 1 DAY),
(15,2,6,'Chuẩn bị wireframe','Layout desktop và mobile.','MEDIUM',1,CURRENT_TIMESTAMP-INTERVAL 2 DAY,1,1,CURRENT_TIMESTAMP-INTERVAL 6 DAY,CURRENT_TIMESTAMP-INTERVAL 3 DAY);
UPDATE tasks SET updated_at=COALESCE(completed_at,created_at);
INSERT INTO tags(id,project_id,name,color) VALUES (1,1,'frontend','#6366f1'),(2,1,'backend','#14b8a6'),(3,1,'documentation','#f59e0b'),(4,2,'design','#ec4899'),(5,2,'web','#608fea');
INSERT INTO task_tags(task_id,tag_id) VALUES (1,1),(2,3),(3,2),(4,1),(4,2),(5,1),(6,2),(7,2),(8,2),(9,3),(10,5),(11,5),(12,4),(13,5),(14,4),(15,4);
INSERT INTO subtasks(task_id,title,is_completed,position) VALUES
(4,'Hiển thị cột động',TRUE,0),(4,'Tạo task card',TRUE,1),(4,'Kéo thả giữa cột',FALSE,2),(4,'Lưu thứ tự',FALSE,3),
(1,'Form FXML',TRUE,0),(1,'Hash BCrypt',FALSE,1),(5,'Primer Dark',TRUE,0),(5,'Kiểm tra tương phản',FALSE,1),
(12,'Phác thảo layout',TRUE,0),(12,'Thêm ảnh',FALSE,1),(12,'Review',FALSE,2);
INSERT INTO comments(task_id,user_id,content) VALUES (4,2,'Đã hoàn thành phần card, nhờ review giúp mình.'),(4,1,'Mình sẽ kiểm tra thứ tự kéo thả trong hôm nay.'),(12,1,'Ưu tiên trải nghiệm trên thiết bị di động nhé.');
INSERT INTO activity_logs(task_id,user_id,action,created_at) SELECT id,created_by,'Tạo task mẫu',created_at FROM tasks;
INSERT INTO activity_logs(task_id,user_id,action,created_at) SELECT id,assignee_id,'Chuyển sang Done',completed_at FROM tasks WHERE completed_at IS NOT NULL;
COMMIT;
