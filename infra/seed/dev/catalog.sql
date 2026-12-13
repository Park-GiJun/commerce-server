-- 생성물이다. 직접 고치지 않는다: node infra/seed/dev/generate.mjs (정본은 infra/seed/catalog.json)
-- 로컬 dev 전용. 조회 화면을 눈으로 보려고 commerce_catalog 에 분류 38개 · 상품 60개를 바로 넣는다 (./dev seed).
-- 이벤트를 내지 않는다. inventory · cart · order 의 사본과 재고 행이 생기지 않는다 (infra/seed/dev/README.md).
-- 다시 돌려도 안전하다 (ON CONFLICT DO NOTHING). 같은 번호가 다른 이름으로 이미 있으면 아무것도 넣지 않고 멈춘다.

BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM category c
        JOIN (VALUES ('C0001', '게이밍 기어'), ('C0002', '키보드'), ('C0003', '풀배열 · 텐키리스'), ('C0004', '컴팩트 키보드'), ('C0005', '로우프로파일 키보드'), ('C0006', '마우스'), ('C0007', '대칭형 마우스'), ('C0008', '인체공학 마우스'), ('C0009', '마우스패드'), ('C0010', '천 패드'), ('C0011', '하드 · 유리 패드'), ('C0012', '컨트롤러'), ('C0013', '게임패드'), ('C0014', '키패드 · 매크로 패드'), ('C0015', '오디오 · 스트리밍'), ('C0016', '헤드셋'), ('C0017', '무선 헤드셋'), ('C0018', '유선 헤드셋'), ('C0019', '게이밍 이어폰'), ('C0020', '스피커'), ('C0021', 'PC 스피커'), ('C0022', '사운드바'), ('C0023', '마이크'), ('C0024', 'USB 마이크'), ('C0025', '마이크 암 · 액세서리'), ('C0026', '웹캠 · 조명'), ('C0027', '웹캠'), ('C0028', '방송 조명'), ('C0029', '액세서리'), ('C0030', '키보드 액세서리'), ('C0031', '키캡 · 스위치'), ('C0032', '손목 받침'), ('C0033', '마우스 액세서리'), ('C0034', '마우스 번지 · 그립'), ('C0035', '충전 독'), ('C0036', '거치 · 정리'), ('C0037', '헤드셋 스탠드'), ('C0038', '케이블')) AS seed (id, name) ON seed.id = c.category_id
        WHERE c.name <> seed.name
    ) OR EXISTS (
        SELECT 1 FROM product p
        JOIN (VALUES ('P0001', 'Takt Kadenz TKL 리니어'), ('P0002', 'Takt Kadenz Pro 75% 무선'), ('P0003', 'Takt Tenuto TKL 무선'), ('P0004', 'Takt Akzent 무선'), ('P0005', 'Takt Synkope 무선'), ('P0006', 'Takt Fermate 천 패드 M'), ('P0007', 'Takt Fermate 글라스'), ('P0008', 'Takt Rondo 무선'), ('P0009', 'Takt Kadenz Pad 12키'), ('P0010', 'Takt Resonanz 무선'), ('P0011', 'Takt Oktave 유선'), ('P0012', 'Takt Motiv 무선 이어폰'), ('P0013', 'Takt Akkord 2.0'), ('P0014', 'Takt Akkord Bar'), ('P0015', 'Takt Arie USB'), ('P0016', 'Takt Arie 붐 암'), ('P0017', 'Takt Blende FHD 60'), ('P0018', 'Takt Blende 링 라이트'), ('P0019', 'Takt Coda PBT 키캡 세트'), ('P0020', 'Takt Coda 손목 받침 TKL'), ('P0021', 'Takt Coda 마우스 번지'), ('P0022', 'Takt Coda 무선 충전 독'), ('P0023', 'Takt Coda 헤드셋 스탠드'), ('P0024', 'Takt Coda 코일 케이블 USB-C'), ('P0025', 'Takt Kadenz 풀배열 택타일'), ('P0026', 'Takt Kadenz Mini 60%'), ('P0027', 'Takt Tenuto 75% 무선'), ('P0028', 'Takt Akzent Pro 무선 8K'), ('P0029', 'Takt Synkope 유선'), ('P0030', 'Takt Fermate 천 패드 XXL'), ('P0031', 'Takt Fermate 하드 패드'), ('P0032', 'Takt Rondo Pro 무선'), ('P0033', 'Takt Kadenz Pad 넘버 17키'), ('P0034', 'Takt Resonanz Pro 무선 ANC'), ('P0035', 'Takt Oktave USB 7.1'), ('P0036', 'Takt Motiv 유선 USB-C'), ('P0037', 'Takt Akkord Mini 2.0'), ('P0038', 'Takt Akkord Bar Pro'), ('P0039', 'Takt Arie Mini'), ('P0040', 'Takt Arie 팝 필터'), ('P0041', 'Takt Blende Pro 4K'), ('P0042', 'Takt Blende 키 라이트'), ('P0043', 'Takt Coda 리니어 스위치 36개'), ('P0044', 'Takt Coda 손목 받침 풀배열'), ('P0045', 'Takt Coda 그립 테이프'), ('P0046', 'Takt Coda 충전 스탠드 Rondo'), ('P0047', 'Takt Coda 헤드셋 행어'), ('P0048', 'Takt Coda 파라코드 마우스 케이블'), ('P0049', 'Takt Metro 풀배열 멤브레인'), ('P0050', 'Takt Kadenz 75% 무선 화이트'), ('P0051', 'Takt Tenuto 풀배열 무선'), ('P0052', 'Takt Auftakt 유선'), ('P0053', 'Takt Synkope Pro 무선'), ('P0054', 'Takt Fermate 천 패드 L'), ('P0055', 'Takt Fermate 글라스 화이트'), ('P0056', 'Takt Rondo 유선'), ('P0057', 'Takt Kadenz Pad 왼손 23키'), ('P0058', 'Takt Resonanz 무선 화이트'), ('P0059', 'Takt Oktave 유선 화이트'), ('P0060', 'Takt Motiv Pro 무선 이어폰')) AS seed (id, name) ON seed.id = p.product_id
        WHERE p.name <> seed.name
    ) THEN
        RAISE EXCEPTION 'dev 시드의 번호가 다른 분류 · 상품에 이미 쓰였다. 빈 DB 에서 다시 한다: ./dev reset && ./dev seed';
    END IF;
END $$;

INSERT INTO category (category_id, parent_id, parent_depth, depth, name, status, created_at) VALUES
    ('C0001', NULL, NULL, 1, '게이밍 기어', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0002', 'C0001', 1, 2, '키보드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0003', 'C0002', 2, 3, '풀배열 · 텐키리스', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0004', 'C0002', 2, 3, '컴팩트 키보드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0005', 'C0002', 2, 3, '로우프로파일 키보드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0006', 'C0001', 1, 2, '마우스', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0007', 'C0006', 2, 3, '대칭형 마우스', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0008', 'C0006', 2, 3, '인체공학 마우스', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0009', 'C0001', 1, 2, '마우스패드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0010', 'C0009', 2, 3, '천 패드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0011', 'C0009', 2, 3, '하드 · 유리 패드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0012', 'C0001', 1, 2, '컨트롤러', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0013', 'C0012', 2, 3, '게임패드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0014', 'C0012', 2, 3, '키패드 · 매크로 패드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0015', NULL, NULL, 1, '오디오 · 스트리밍', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0016', 'C0015', 1, 2, '헤드셋', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0017', 'C0016', 2, 3, '무선 헤드셋', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0018', 'C0016', 2, 3, '유선 헤드셋', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0019', 'C0016', 2, 3, '게이밍 이어폰', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0020', 'C0015', 1, 2, '스피커', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0021', 'C0020', 2, 3, 'PC 스피커', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0022', 'C0020', 2, 3, '사운드바', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0023', 'C0015', 1, 2, '마이크', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0024', 'C0023', 2, 3, 'USB 마이크', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0025', 'C0023', 2, 3, '마이크 암 · 액세서리', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0026', 'C0015', 1, 2, '웹캠 · 조명', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0027', 'C0026', 2, 3, '웹캠', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0028', 'C0026', 2, 3, '방송 조명', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0029', NULL, NULL, 1, '액세서리', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0030', 'C0029', 1, 2, '키보드 액세서리', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0031', 'C0030', 2, 3, '키캡 · 스위치', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0032', 'C0030', 2, 3, '손목 받침', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0033', 'C0029', 1, 2, '마우스 액세서리', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0034', 'C0033', 2, 3, '마우스 번지 · 그립', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0035', 'C0033', 2, 3, '충전 독', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0036', 'C0029', 1, 2, '거치 · 정리', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0037', 'C0036', 2, 3, '헤드셋 스탠드', 'ACTIVE', '2026-12-01T00:00:00.000Z'),
    ('C0038', 'C0036', 2, 3, '케이블', 'ACTIVE', '2026-12-01T00:00:00.000Z')
ON CONFLICT DO NOTHING;

INSERT INTO product (product_id, category_id, category_depth, name, description, price, image_url, status, created_at, published_at) VALUES
    ('P0001', 'C0003', 3, 'Takt Kadenz TKL 리니어', 'Takt의 주력 기계식 키보드 Kadenz의 텐키리스 모델입니다. 공장 윤활한 리니어 스위치와 핫스왑 기판, 이중사출 PBT 키캡을 썼습니다. 분리형 USB-C 케이블로 잇고 폴링 레이트는 1,000Hz입니다.', 149000, '/images/products/kadenz-tkl-linear.webp', 'PUBLISHED', '2026-12-01T00:00:00.000Z', '2026-12-02T00:00:00.000Z'),
    ('P0002', 'C0004', 3, 'Takt Kadenz Pro 75% 무선', 'Kadenz의 고급 모델입니다. 알루미늄 상판의 75% 배열에 자석축을 써서 입력 지점을 0.1mm 단위로 정하고 래피드 트리거를 지원합니다. 2.4GHz · 블루투스 · 유선 세 가지로 잇고 2.4GHz에서 폴링 레이트는 4,000Hz입니다.', 259000, '/images/products/kadenz-pro-75-wireless.webp', 'PUBLISHED', '2026-12-01T00:01:00.000Z', '2026-12-02T00:01:00.000Z'),
    ('P0003', 'C0005', 3, 'Takt Tenuto TKL 무선', '높이 18mm의 로우프로파일 라인 Tenuto입니다. 얕은 키 스트로크의 로우프로파일 리니어 스위치와 알루미늄 상판을 썼습니다. 2.4GHz · 블루투스로 잇고 백라이트를 끄면 한 번 충전으로 200시간을 씁니다.', 189000, '/images/products/tenuto-tkl-wireless.webp', 'PUBLISHED', '2026-12-01T00:02:00.000Z', '2026-12-02T00:02:00.000Z'),
    ('P0004', 'C0007', 3, 'Takt Akzent 무선', '58g의 초경량 대칭형 마우스 Akzent입니다. 26,000DPI 광학 센서와 광 스위치를 썼고 2.4GHz 무선에서 폴링 레이트는 1,000Hz입니다. 한 번 충전으로 90시간을 씁니다.', 119000, '/images/products/akzent-wireless.webp', 'PUBLISHED', '2026-12-01T00:03:00.000Z', '2026-12-02T00:03:00.000Z'),
    ('P0005', 'C0008', 3, 'Takt Synkope 무선', '오른손에 맞춘 인체공학 라인 Synkope입니다. 엄지 받침과 사이드 버튼 다섯 개, 틸트 휠이 있고 26,000DPI 센서를 썼습니다. 2.4GHz · 블루투스로 잇습니다.', 129000, '/images/products/synkope-wireless.webp', 'PUBLISHED', '2026-12-01T00:04:00.000Z', '2026-12-02T00:04:00.000Z'),
    ('P0006', 'C0010', 3, 'Takt Fermate 천 패드 M', '마우스패드 라인 Fermate의 360×300mm 천 패드입니다. 미끄러짐과 멈춤의 균형을 잡은 표면에 두께 3mm, 가장자리는 박음질로 마감했습니다.', 19000, '/images/products/fermate-cloth-m.webp', 'PUBLISHED', '2026-12-01T00:05:00.000Z', '2026-12-02T00:05:00.000Z'),
    ('P0007', 'C0011', 3, 'Takt Fermate 글라스', '미세하게 식각한 강화유리 패드입니다. 490×420mm, 두께 3.5mm이고 표면이 닳지 않아 미끄러짐이 일정합니다. PTFE 피트와 함께 쓰는 것을 권합니다.', 99000, '/images/products/fermate-glass.webp', 'PUBLISHED', '2026-12-01T00:06:00.000Z', '2026-12-02T00:06:00.000Z'),
    ('P0008', 'C0013', 3, 'Takt Rondo 무선', 'PC와 모바일에 쓰는 무선 게임패드 Rondo입니다. 홀 효과 스틱이라 쏠림이 생기지 않고, 2.4GHz · 블루투스 · 유선으로 잇습니다. 한 번 충전으로 30시간을 씁니다.', 79000, '/images/products/rondo-wireless.webp', 'PUBLISHED', '2026-12-01T00:07:00.000Z', '2026-12-02T00:07:00.000Z'),
    ('P0009', 'C0014', 3, 'Takt Kadenz Pad 12키', 'Kadenz와 같은 스위치를 쓴 12키 매크로 패드입니다. 다이얼 두 개와 핫스왑 기판을 갖췄고 키마다 매크로와 레이어를 정합니다.', 59000, '/images/products/kadenz-pad-12.webp', 'PUBLISHED', '2026-12-01T00:08:00.000Z', '2026-12-02T00:08:00.000Z'),
    ('P0010', 'C0017', 3, 'Takt Resonanz 무선', 'Takt의 주력 헤드셋 Resonanz입니다. 50mm 드라이버와 분리형 단일 지향성 마이크를 썼고 2.4GHz · 블루투스를 동시에 잇습니다. 무게 290g, 한 번 충전으로 70시간을 씁니다.', 189000, '/images/products/resonanz-wireless.webp', 'PUBLISHED', '2026-12-01T00:09:00.000Z', '2026-12-02T00:09:00.000Z'),
    ('P0011', 'C0018', 3, 'Takt Oktave 유선', '보급 라인 Oktave의 3.5mm 유선 헤드셋입니다. 40mm 드라이버와 접이식 마이크를 썼고 무게는 240g입니다. PC와 콘솔, 휴대 기기에 그대로 꽂아 씁니다.', 59000, '/images/products/oktave-wired.webp', 'PUBLISHED', '2026-12-01T00:10:00.000Z', '2026-12-02T00:10:00.000Z'),
    ('P0012', 'C0019', 3, 'Takt Motiv 무선 이어폰', '지연이 낮은 2.4GHz USB-C 동글을 함께 넣은 무선 이어폰 Motiv입니다. 블루투스로도 잇고 능동 소음 차단을 지원합니다. 케이스를 포함해 30시간을 씁니다.', 139000, '/images/products/motiv-wireless.webp', 'PUBLISHED', '2026-12-01T00:11:00.000Z', '2026-12-02T00:11:00.000Z'),
    ('P0013', 'C0021', 3, 'Takt Akkord 2.0', '책상 위에 두는 2채널 스피커 Akkord입니다. 3인치 풀레인지 드라이버와 뒷면 패시브 라디에이터를 썼고 USB-C · 블루투스 · 3.5mm로 잇습니다.', 119000, '/images/products/akkord-2ch.webp', 'PUBLISHED', '2026-12-01T00:12:00.000Z', '2026-12-02T00:12:00.000Z'),
    ('P0014', 'C0022', 3, 'Takt Akkord Bar', '모니터 아래에 놓는 길이 500mm의 사운드바입니다. 풀레인지 드라이버 두 개와 패시브 라디에이터 두 개를 썼고 USB-C 케이블 하나로 전원과 소리를 잇습니다.', 149000, '/images/products/akkord-bar.webp', 'PUBLISHED', '2026-12-01T00:13:00.000Z', '2026-12-02T00:13:00.000Z'),
    ('P0015', 'C0024', 3, 'Takt Arie USB', '방송과 음성 대화에 쓰는 USB 콘덴서 마이크 Arie입니다. 단일 지향성 캡슐에 24비트 96kHz로 녹음하고, 터치 음소거와 게인 다이얼, 헤드폰 모니터 단자가 있습니다.', 129000, '/images/products/arie-usb.webp', 'PUBLISHED', '2026-12-01T00:14:00.000Z', '2026-12-02T00:14:00.000Z'),
    ('P0016', 'C0025', 3, 'Takt Arie 붐 암', '모니터 아래로 낮게 지나가는 로우프로파일 붐 암입니다. 책상에 클램프로 고정하고 케이블을 암 안쪽 홈에 숨깁니다. 1kg까지 버팁니다.', 69000, '/images/products/arie-boom-arm.webp', 'PUBLISHED', '2026-12-01T00:15:00.000Z', '2026-12-02T00:15:00.000Z'),
    ('P0017', 'C0027', 3, 'Takt Blende FHD 60', '1080p 60프레임으로 찍는 웹캠 Blende입니다. 자동 초점과 물리 가림막, 소음 억제 마이크 두 개를 갖췄고 모니터 위나 삼각대에 답니다.', 89000, '/images/products/blende-fhd.webp', 'PUBLISHED', '2026-12-01T00:16:00.000Z', '2026-12-02T00:16:00.000Z'),
    ('P0018', 'C0028', 3, 'Takt Blende 링 라이트', '웹캠을 가운데에 두고 쓰는 지름 25cm의 링 라이트입니다. 밝기 열 단계, 색온도 세 단계를 조절하고 USB로 전원을 받습니다. 책상 삼각대가 들어 있습니다.', 49000, '/images/products/blende-ring-light.webp', 'PUBLISHED', '2026-12-01T00:17:00.000Z', '2026-12-02T00:17:00.000Z'),
    ('P0019', 'C0031', 3, 'Takt Coda PBT 키캡 세트', '액세서리 라인 Coda의 이중사출 PBT 키캡 세트입니다. 134키 구성이라 60%부터 풀배열까지 맞고 백라이트가 글자로 비칩니다.', 39000, '/images/products/coda-keycap-pbt.webp', 'PUBLISHED', '2026-12-01T00:18:00.000Z', '2026-12-02T00:18:00.000Z'),
    ('P0020', 'C0032', 3, 'Takt Coda 손목 받침 TKL', '텐키리스 키보드 폭에 맞춘 메모리폼 손목 받침입니다. 겉은 인조 가죽이고 바닥은 미끄럼 방지 고무입니다.', 29000, '/images/products/coda-wrist-rest-tkl.webp', 'PUBLISHED', '2026-12-01T00:19:00.000Z', '2026-12-02T00:19:00.000Z'),
    ('P0021', 'C0034', 3, 'Takt Coda 마우스 번지', '유선 마우스의 케이블을 들어 올려 끌림을 없애는 번지입니다. 무게추가 든 받침과 스프링 암으로 케이블을 잡습니다.', 25000, '/images/products/coda-bungee.webp', 'PUBLISHED', '2026-12-01T00:20:00.000Z', '2026-12-02T00:20:00.000Z'),
    ('P0022', 'C0035', 3, 'Takt Coda 무선 충전 독', 'Akzent와 Synkope 무선 모델을 올려 두면 충전되는 자석식 독입니다. 2.4GHz 동글을 독에 꽂아 수신 거리를 줄일 수 있습니다.', 49000, '/images/products/coda-charge-dock.webp', 'PUBLISHED', '2026-12-01T00:21:00.000Z', '2026-12-02T00:21:00.000Z'),
    ('P0023', 'C0037', 3, 'Takt Coda 헤드셋 스탠드', '알루미늄 기둥에 무게추 받침을 단 헤드셋 스탠드입니다. 받침에 USB-A 단자 두 개가 있어 동글이나 충전 케이블을 꽂습니다.', 35000, '/images/products/coda-headset-stand.webp', 'PUBLISHED', '2026-12-01T00:22:00.000Z', '2026-12-02T00:22:00.000Z'),
    ('P0024', 'C0038', 3, 'Takt Coda 코일 케이블 USB-C', '키보드에 쓰는 코일형 USB-C 케이블입니다. 길이 1.5m이고 가운데 금속 커넥터를 돌려 분리합니다. 겉은 직조 슬리브입니다.', 29000, '/images/products/coda-cable-coiled.webp', 'PUBLISHED', '2026-12-01T00:23:00.000Z', '2026-12-02T00:23:00.000Z'),
    ('P0025', 'C0003', 3, 'Takt Kadenz 풀배열 택타일', '숫자 키패드까지 갖춘 Kadenz 풀배열 모델입니다. 걸림이 또렷한 택타일 스위치와 핫스왑 기판을 썼고, 오른쪽 위에 볼륨 다이얼과 미디어 키가 있습니다.', 169000, '/images/products/kadenz-full-tactile.webp', 'PUBLISHED', '2026-12-01T00:24:00.000Z', '2026-12-02T00:24:00.000Z'),
    ('P0026', 'C0004', 3, 'Takt Kadenz Mini 60%', '방향키와 기능 키 줄을 덜어 낸 60% 배열의 Kadenz입니다. 마우스를 넓게 쓰는 낮은 감도 사용자에게 맞습니다. 리니어 스위치와 핫스왑 기판, 분리형 USB-C 케이블을 썼습니다.', 119000, '/images/products/kadenz-mini-60.webp', 'PUBLISHED', '2026-12-01T00:25:00.000Z', '2026-12-02T00:25:00.000Z'),
    ('P0027', 'C0005', 3, 'Takt Tenuto 75% 무선', 'Tenuto의 75% 배열 모델입니다. 방향키와 기능 키 줄을 남기고 폭을 줄였습니다. 로우프로파일 리니어 스위치를 썼고 2.4GHz · 블루투스로 잇습니다. 무게는 480g입니다.', 169000, '/images/products/tenuto-75-wireless.webp', 'PUBLISHED', '2026-12-01T00:26:00.000Z', '2026-12-02T00:26:00.000Z'),
    ('P0028', 'C0007', 3, 'Takt Akzent Pro 무선 8K', 'Akzent의 대회용 모델입니다. 무게를 49g까지 줄이고 폴링 레이트 8,000Hz 동글을 함께 넣었습니다. 35,000DPI 센서와 광 스위치, PTFE 피트를 썼습니다.', 189000, '/images/products/akzent-pro-8k.webp', 'PUBLISHED', '2026-12-01T00:27:00.000Z', '2026-12-02T00:27:00.000Z'),
    ('P0029', 'C0008', 3, 'Takt Synkope 유선', 'Synkope의 유선 모델입니다. 같은 오른손 인체공학 셸에 20,000DPI 센서와 파라코드 케이블을 달았습니다. 배터리가 없어 82g입니다.', 69000, '/images/products/synkope-wired.webp', 'PUBLISHED', '2026-12-01T00:28:00.000Z', '2026-12-02T00:28:00.000Z'),
    ('P0030', 'C0010', 3, 'Takt Fermate 천 패드 XXL', '키보드까지 올리는 940×410mm 장패드입니다. M과 같은 표면이고 두께는 4mm, 바닥은 미끄럼 방지 고무입니다.', 39000, '/images/products/fermate-cloth-xxl.webp', 'PUBLISHED', '2026-12-01T00:29:00.000Z', '2026-12-02T00:29:00.000Z'),
    ('P0031', 'C0011', 3, 'Takt Fermate 하드 패드', '미세한 요철을 낸 폴리카보네이트 하드 패드입니다. 450×400mm, 두께 2mm이고 천 패드보다 빠르게 미끄러집니다. 물로 닦아 씁니다.', 35000, '/images/products/fermate-hard.webp', 'PUBLISHED', '2026-12-01T00:30:00.000Z', '2026-12-02T00:30:00.000Z'),
    ('P0032', 'C0013', 3, 'Takt Rondo Pro 무선', 'Rondo의 고급 모델입니다. 홀 효과 스틱과 트리거, 뒷면 패들 네 개, 트리거 스톱을 갖췄고 충전 거치대가 들어 있습니다. 폴링 레이트는 1,000Hz입니다.', 179000, '/images/products/rondo-pro.webp', 'PUBLISHED', '2026-12-01T00:31:00.000Z', '2026-12-02T00:31:00.000Z'),
    ('P0033', 'C0014', 3, 'Takt Kadenz Pad 넘버 17키', '텐키리스와 컴팩트 키보드 옆에 두는 17키 숫자 패드입니다. Kadenz와 같은 스위치와 핫스왑 기판을 썼고 USB-C로 잇습니다. 키보드의 왼쪽에 두고 쓸 수도 있습니다.', 49000, '/images/products/kadenz-pad-numpad.webp', 'PUBLISHED', '2026-12-01T00:32:00.000Z', '2026-12-02T00:32:00.000Z'),
    ('P0034', 'C0017', 3, 'Takt Resonanz Pro 무선 ANC', 'Resonanz의 고급 모델입니다. 능동 소음 차단과 주변 소리 듣기, 교체형 배터리 두 개와 충전 베이스를 갖췄습니다. 2.4GHz · 블루투스 · 3.5mm 유선으로 잇습니다.', 329000, '/images/products/resonanz-pro.webp', 'PUBLISHED', '2026-12-01T00:33:00.000Z', '2026-12-02T00:33:00.000Z'),
    ('P0035', 'C0018', 3, 'Takt Oktave USB 7.1', 'USB 사운드 카드가 들어 있는 Oktave입니다. 가상 7.1 채널과 마이크 소음 억제를 지원하고 케이블의 리모컨으로 음량과 마이크를 조절합니다.', 79000, '/images/products/oktave-usb-71.webp', 'PUBLISHED', '2026-12-01T00:34:00.000Z', '2026-12-02T00:34:00.000Z'),
    ('P0036', 'C0019', 3, 'Takt Motiv 유선 USB-C', 'USB-C에 바로 꽂는 유선 이어폰입니다. 10mm 드라이버와 케이블의 마이크 · 리모컨을 갖췄고 지연이 없습니다. 휴대용 게임기와 휴대 기기에 맞습니다.', 39000, '/images/products/motiv-wired-usbc.webp', 'PUBLISHED', '2026-12-01T00:35:00.000Z', '2026-12-02T00:35:00.000Z'),
    ('P0037', 'C0021', 3, 'Takt Akkord Mini 2.0', '한 손에 들어오는 작은 2채널 스피커입니다. 2인치 드라이버를 썼고 USB-C 케이블 하나로 전원과 소리를 잇습니다. 앞면 다이얼로 음량을 조절합니다.', 59000, '/images/products/akkord-mini.webp', 'PUBLISHED', '2026-12-01T00:36:00.000Z', '2026-12-02T00:36:00.000Z'),
    ('P0038', 'C0022', 3, 'Takt Akkord Bar Pro', '무선 서브우퍼가 딸린 Akkord Bar의 고급 모델입니다. 길이 600mm에 드라이버 네 개를 넣었고 USB-C · 블루투스 · 광 입력으로 잇습니다.', 249000, '/images/products/akkord-bar-pro.webp', 'PUBLISHED', '2026-12-01T00:37:00.000Z', '2026-12-02T00:37:00.000Z'),
    ('P0039', 'C0024', 3, 'Takt Arie Mini', '책상을 덜 차지하는 작은 Arie입니다. 단일 지향성 캡슐과 터치 음소거를 갖췄고 기울기를 조절하는 받침대가 달려 있습니다.', 59000, '/images/products/arie-mini.webp', 'PUBLISHED', '2026-12-01T00:38:00.000Z', '2026-12-02T00:38:00.000Z'),
    ('P0040', 'C0025', 3, 'Takt Arie 팝 필터', 'Arie USB와 Arie Mini에 끼우는 이중 메시 팝 필터입니다. 파열음을 줄이고 도구 없이 끼웠다 뺍니다.', 15000, '/images/products/arie-pop-filter.webp', 'PUBLISHED', '2026-12-01T00:39:00.000Z', '2026-12-02T00:39:00.000Z'),
    ('P0041', 'C0027', 3, 'Takt Blende Pro 4K', 'Blende의 고급 모델입니다. 1/1.8인치 센서로 4K 30프레임 · 1080p 60프레임을 찍고 어두운 방에서도 노이즈가 적습니다. HDR과 물리 가림막을 갖췄습니다.', 219000, '/images/products/blende-4k.webp', 'PUBLISHED', '2026-12-01T00:40:00.000Z', '2026-12-02T00:40:00.000Z'),
    ('P0042', 'C0028', 3, 'Takt Blende 키 라이트', '얼굴을 고르게 비추는 방송용 LED 패널입니다. 밝기는 1,400루멘까지, 색온도는 2,900K에서 7,000K까지 조절하고 책상 클램프 폴이 들어 있습니다.', 129000, '/images/products/blende-key-light.webp', 'DRAFT', '2026-12-01T00:41:00.000Z', NULL),
    ('P0043', 'C0031', 3, 'Takt Coda 리니어 스위치 36개', 'Kadenz에 들어가는 것과 같은 공장 윤활 리니어 스위치 36개입니다. 5핀이고 핫스왑 기판에 그대로 꽂습니다. 입력 압력은 45g입니다.', 24000, '/images/products/coda-switch-linear-36.webp', 'PUBLISHED', '2026-12-01T00:42:00.000Z', '2026-12-02T00:42:00.000Z'),
    ('P0044', 'C0032', 3, 'Takt Coda 손목 받침 풀배열', '풀배열 키보드 폭에 맞춘 메모리폼 손목 받침입니다. TKL 모델과 같은 소재이고 길이는 440mm입니다.', 33000, '/images/products/coda-wrist-rest-full.webp', 'PUBLISHED', '2026-12-01T00:43:00.000Z', '2026-12-02T00:43:00.000Z'),
    ('P0045', 'C0034', 3, 'Takt Coda 그립 테이프', 'Akzent와 Synkope의 모양에 맞춰 잘라 둔 미끄럼 방지 그립 테이프입니다. 두께 0.5mm이고 떼어도 자국이 남지 않습니다.', 9900, NULL, 'PUBLISHED', '2026-12-01T00:44:00.000Z', '2026-12-02T00:44:00.000Z'),
    ('P0046', 'C0035', 3, 'Takt Coda 충전 스탠드 Rondo', 'Rondo 무선 게임패드를 세워 두면 충전되는 스탠드입니다. 접점이 자석이라 올려 두기만 하면 붙습니다. Rondo Pro에는 같은 스탠드가 들어 있습니다.', 39000, '/images/products/coda-charge-stand-rondo.webp', 'PUBLISHED', '2026-12-01T00:45:00.000Z', '2026-12-02T00:45:00.000Z'),
    ('P0047', 'C0037', 3, 'Takt Coda 헤드셋 행어', '책상 상판에 클램프로 물리는 헤드셋 걸이입니다. 두께 40mm까지의 상판에 맞고 걸이가 돌아가 책상 아래로 넣어 둘 수 있습니다.', 15000, '/images/products/coda-headset-hanger.webp', 'PUBLISHED', '2026-12-01T00:46:00.000Z', '2026-12-02T00:46:00.000Z'),
    ('P0048', 'C0038', 3, 'Takt Coda 파라코드 마우스 케이블', '유선 마우스의 케이블을 가볍게 바꾸는 파라코드 USB-C 케이블입니다. 길이 1.8m이고 Auftakt와 Synkope 유선에 맞습니다.', 19000, '/images/products/coda-cable-paracord.webp', 'PUBLISHED', '2026-12-01T00:47:00.000Z', '2026-12-02T00:47:00.000Z'),
    ('P0049', 'C0003', 3, 'Takt Metro 풀배열 멤브레인', '처음 쓰는 게이밍 키보드로 만든 보급 라인 Metro입니다. 조용한 멤브레인 키와 생활 방수, 단색 백라이트를 갖췄고 26키 동시 입력을 지원합니다.', 39000, '/images/products/metro-full.webp', 'PUBLISHED', '2026-12-01T00:48:00.000Z', '2026-12-02T00:48:00.000Z'),
    ('P0050', 'C0004', 3, 'Takt Kadenz 75% 무선 화이트', 'Kadenz의 75% 무선 모델을 흰색으로 냈습니다. 공장 윤활한 리니어 스위치와 핫스왑 기판, 흰색 이중사출 PBT 키캡을 썼고 2.4GHz · 블루투스 · 유선으로 잇습니다. 오른쪽 위에 볼륨 다이얼이 있습니다.', 179000, '/images/products/kadenz-75-wireless-white.webp', 'PUBLISHED', '2026-12-01T00:49:00.000Z', '2026-12-02T00:49:00.000Z'),
    ('P0051', 'C0005', 3, 'Takt Tenuto 풀배열 무선', '숫자 키패드까지 갖춘 Tenuto입니다. 높이 18mm의 알루미늄 상판에 로우프로파일 리니어 스위치를 썼고 2.4GHz · 블루투스로 세 대까지 바꿔 가며 잇습니다.', 209000, '/images/products/tenuto-full-wireless.webp', 'PUBLISHED', '2026-12-01T00:50:00.000Z', '2026-12-02T00:50:00.000Z'),
    ('P0052', 'C0007', 3, 'Takt Auftakt 유선', '보급 라인 Auftakt의 유선 대칭형 마우스입니다. 12,000DPI 센서와 버튼 여섯 개, 부드러운 파라코드 케이블을 갖췄고 무게는 69g입니다.', 29000, '/images/products/auftakt-wired.webp', 'PUBLISHED', '2026-12-01T00:51:00.000Z', '2026-12-02T00:51:00.000Z'),
    ('P0053', 'C0008', 3, 'Takt Synkope Pro 무선', 'Synkope의 고급 모델입니다. 같은 오른손 셸에서 무게를 63g까지 줄이고 35,000DPI 센서와 광 스위치를 넣었습니다. 폴링 레이트는 4,000Hz이고 한 번 충전으로 95시간을 씁니다.', 179000, '/images/products/synkope-pro-wireless.webp', 'PUBLISHED', '2026-12-01T00:52:00.000Z', '2026-12-02T00:52:00.000Z'),
    ('P0054', 'C0010', 3, 'Takt Fermate 천 패드 L', '450×400mm의 천 패드입니다. M과 같은 표면이고 낮은 감도로 넓게 움직이는 사용자에게 맞습니다. 두께 3mm, 가장자리는 박음질로 마감했습니다.', 27000, '/images/products/fermate-cloth-l.webp', 'PUBLISHED', '2026-12-01T00:53:00.000Z', '2026-12-02T00:53:00.000Z'),
    ('P0055', 'C0011', 3, 'Takt Fermate 글라스 화이트', 'Fermate 글라스의 흰색 모델입니다. 490×420mm, 두께 3.5mm의 식각 강화유리이고 바닥 전체가 미끄럼 방지 실리콘입니다.', 105000, '/images/products/fermate-glass-white.webp', 'PUBLISHED', '2026-12-01T00:54:00.000Z', '2026-12-02T00:54:00.000Z'),
    ('P0056', 'C0013', 3, 'Takt Rondo 유선', 'Rondo의 유선 모델입니다. 같은 홀 효과 스틱을 쓰고 배터리가 없어 가볍습니다. 분리형 USB-C 케이블 3m가 들어 있고 폴링 레이트는 1,000Hz입니다.', 45000, '/images/products/rondo-wired.webp', 'PUBLISHED', '2026-12-01T00:55:00.000Z', '2026-12-02T00:55:00.000Z'),
    ('P0057', 'C0014', 3, 'Takt Kadenz Pad 왼손 23키', '왼손만으로 조작하는 게이밍 키패드입니다. Kadenz와 같은 스위치의 23키에 엄지 스틱과 손목 받침을 붙였습니다. 키마다 매크로와 레이어를 정합니다.', 99000, '/images/products/kadenz-pad-left.webp', 'PUBLISHED', '2026-12-01T00:56:00.000Z', '2026-12-02T00:56:00.000Z'),
    ('P0058', 'C0017', 3, 'Takt Resonanz 무선 화이트', 'Resonanz 무선을 흰색으로 냈습니다. 50mm 드라이버와 분리형 마이크, 2.4GHz · 블루투스 동시 연결은 같고 이어 쿠션은 회색 패브릭입니다.', 189000, '/images/products/resonanz-wireless-white.webp', 'PUBLISHED', '2026-12-01T00:57:00.000Z', '2026-12-02T00:57:00.000Z'),
    ('P0059', 'C0018', 3, 'Takt Oktave 유선 화이트', 'Oktave 유선의 흰색 모델입니다. 40mm 드라이버와 접이식 마이크, 3.5mm 단자는 같습니다.', 59000, '/images/products/oktave-wired-white.webp', 'PUBLISHED', '2026-12-01T00:58:00.000Z', '2026-12-02T00:58:00.000Z'),
    ('P0060', 'C0019', 3, 'Takt Motiv Pro 무선 이어폰', 'Motiv의 고급 모델입니다. 드라이버를 둘로 나눠 넣었고 능동 소음 차단이 귀 모양에 맞춰 조절됩니다. 2.4GHz 동글과 블루투스를 동시에 잇고 케이스는 무선 충전을 지원합니다.', 199000, '/images/products/motiv-pro-wireless.webp', 'PUBLISHED', '2026-12-01T00:59:00.000Z', '2026-12-02T00:59:00.000Z')
ON CONFLICT DO NOTHING;

SELECT setval('category_id_seq', GREATEST((SELECT last_value FROM category_id_seq), 38));
SELECT setval('product_id_seq', GREATEST((SELECT last_value FROM product_id_seq), 60));

COMMIT;
