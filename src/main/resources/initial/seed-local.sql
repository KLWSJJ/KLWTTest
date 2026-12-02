-- SUPER 관리자 (비밀번호: "admin1234")
INSERT IGNORE INTO users (name, email, password, phone, created_at, created_by, updated_at, updated_by)
VALUES ('슈퍼관리자', 'admin@admin.com', '$2a$10$vqmtVZJ77Y9atzOVCEGTEuOLwQIxoUv87e2qWhkX/QDRuV7CVUbna', '01012345678',
        NOW(), 0, NOW(), 0);

INSERT IGNORE INTO admins (user_id, admin_level, appointed_at, created_at, created_by, updated_at, updated_by)
VALUES ((SELECT id FROM users WHERE email = 'admin@admin.com'), 'SUPER', NOW(), NOW(), 0, NOW(), 0);

-- 상품 데이터 (id 고정 → 재시작해도 중복 안 됨)
SET @admin_id = (SELECT a.id FROM admins a JOIN users u ON a.user_id = u.id WHERE u.email = 'admin@admin.com');

INSERT IGNORE INTO products (id, admin_id, name, price, stock, status, description, image_url, created_at, updated_at)
VALUES (1,  @admin_id, '게이밍 노트북 15인치', 1000, 15, 'ON_SALE', 'RTX 그래픽과 165Hz 디스플레이를 갖춘 고성능 게이밍 노트북.', 'https://example.com/images/laptop-gaming.png', NOW(), NOW()),
       (2,  @admin_id, '울트라북 13인치', 2000, 30, 'ON_SALE', '1kg 초경량 바디에 18시간 배터리로 이동이 잦은 분께 추천.', 'https://example.com/images/laptop-ultra.png', NOW(), NOW()),
       (3,  @admin_id, '27인치 QHD 모니터', 3000, 40, 'ON_SALE', 'IPS 패널과 144Hz 주사율로 작업과 게임 모두 쾌적한 모니터.', 'https://example.com/images/monitor-27.png', NOW(), NOW()),
       (4,  @admin_id, '기계식 키보드 (갈축)', 1000, 80, 'ON_SALE', '텐키리스 배열의 무선 기계식 키보드. 부드러운 갈축 타건감.', 'https://example.com/images/keyboard-brown.png', NOW(), NOW()),
       (5,  @admin_id, '무선 게이밍 마우스', 1000, 120, 'ON_SALE', '60g 초경량 무선 마우스. 26000 DPI 센서로 정밀한 컨트롤.', 'https://example.com/images/mouse-wireless.png', NOW(), NOW()),
       (6,  @admin_id, 'USB-C 멀티 허브', 4000, 200, 'ON_SALE', 'HDMI, USB 3.2, SD 카드 슬롯을 하나로 연결하는 멀티 허브.', 'https://example.com/images/hub-usbc.png', NOW(), NOW()),
       (7,  @admin_id, 'NVMe SSD 1TB', 3000, 60, 'ON_SALE', 'PCIe 4.0 지원, 최대 읽기 7000MB/s의 고속 SSD.', 'https://example.com/images/ssd-1tb.png', NOW(), NOW()),
       (8,  @admin_id, '노이즈캔슬링 헤드셋', 2000, 3, 'ON_SALE', '액티브 노이즈 캔슬링과 30시간 재생을 지원하는 무선 헤드셋.', 'https://example.com/images/headset-anc.png', NOW(), NOW()),
       (9,  @admin_id, '4K 웹캠', 1000, 5, 'ON_SALE', '오토포커스와 듀얼 마이크로 화상회의에 최적화된 웹캠.', 'https://example.com/images/webcam-4k.png', NOW(), NOW()),
       (10, @admin_id, '그래픽카드 RTX 시리즈', 5000, 0, 'SOLDOUT', '12GB GDDR6X 메모리를 탑재한 고성능 그래픽카드.', 'https://example.com/images/gpu.png', NOW(), NOW()),
       (11, @admin_id, '구형 블루투스 스피커', 3000, 10, 'DISCONTINUED', '단종된 휴대용 블루투스 스피커.', 'https://example.com/images/speaker-old.png', NOW(), NOW());