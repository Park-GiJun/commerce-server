package com.gijun.commerce.client.demo

internal object SeedCatalog {
    val CATEGORIES: List<SeedCategory> =
        listOf(
            SeedCategory(
                name = "주변기기",
                children =
                    listOf(
                        SeedCategory(
                            name = "입력 장치",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "키보드",
                                        products =
                                            listOf(
                                                SeedProduct("kb-mech-87-red", "기계식 키보드 87키 적축", "텐키리스 배열의 적축 기계식 키보드입니다. 핫스왑을 지원합니다.", 89000, 40, true, "/images/products/kb-mech-87-red.webp"),
                                                SeedProduct("kb-mech-104-blue", "기계식 키보드 104키 청축", "풀 배열의 청축 기계식 키보드입니다. 백라이트가 있습니다.", 99000, 25, true, "/images/products/kb-mech-104-blue.webp"),
                                                SeedProduct("kb-wireless-slim", "무선 키보드 슬림", "블루투스로 세 대까지 잇는 얇은 팬터그래프 키보드입니다.", 45000, 60, true, "/images/products/kb-wireless-slim.webp"),
                                                SeedProduct("kb-split-ergo", "인체공학 분리형 키보드", "좌우가 나뉜 인체공학 배열의 기계식 키보드입니다.", 189000, 8, true, "/images/products/kb-split-ergo.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "마우스",
                                        products =
                                            listOf(
                                                SeedProduct("mouse-wireless-silent", "무선 마우스 무소음", "클릭 소리가 작은 2.4GHz 무선 마우스입니다.", 27000, 80, true, "/images/products/mouse-wireless-silent.webp"),
                                                SeedProduct("mouse-gaming-wired", "게이밍 마우스 유선", "버튼 여섯 개와 59g 몸체의 유선 게이밍 마우스입니다.", 64000, 35, true, "/images/products/mouse-gaming-wired.webp"),
                                                SeedProduct("mouse-vertical", "버티컬 마우스", "손목을 세워 잡는 인체공학 무선 마우스입니다.", 38000, 30, true, "/images/products/mouse-vertical.webp"),
                                                SeedProduct("mouse-trackball", "트랙볼 마우스", "엄지로 볼을 굴리는 무선 트랙볼입니다.", 72000, 12, true, "/images/products/mouse-trackball.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "마우스패드",
                                        products =
                                            listOf(
                                                SeedProduct("pad-cloth-large", "장패드 900×400", "키보드와 마우스를 함께 올리는 천 장패드입니다.", 15900, 120, true, "/images/products/pad-cloth-large.webp"),
                                                SeedProduct("pad-hard-medium", "하드 마우스패드", "표면이 매끄러운 폴리카보네이트 패드입니다.", 22000, 45, true, "/images/products/pad-hard-medium.webp"),
                                                SeedProduct("pad-wrist-gel", "손목 받침 마우스패드", "젤 손목 받침이 붙은 마우스패드입니다.", 12900, 70, true, "/images/products/pad-wrist-gel.webp"),
                                                SeedProduct("pad-glass", "강화유리 마우스패드", "미세 가공한 강화유리 표면의 패드입니다.", 79000, 6, true, "/images/products/pad-glass.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "음향 · 영상",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "헤드셋",
                                        products =
                                            listOf(
                                                SeedProduct("headset-wired-gaming", "게이밍 헤드셋 유선", "붐 마이크가 달린 3.5mm 유선 헤드셋입니다.", 49000, 50, true, "/images/products/headset-wired-gaming.webp"),
                                                SeedProduct("headset-wireless", "무선 헤드셋", "2.4GHz 동글과 블루투스를 함께 쓰는 무선 헤드셋입니다.", 129000, 22, true, "/images/products/headset-wireless.webp"),
                                                SeedProduct("headphones-anc", "노이즈 캔슬링 헤드폰", "주변 소리를 줄여 주는 무선 헤드폰입니다.", 198000, 14, true, "/images/products/headphones-anc.webp"),
                                                SeedProduct("earbuds-wireless", "무선 이어폰", "충전 케이스가 딸린 무선 이어폰입니다.", 89000, 0, true, "/images/products/earbuds-wireless.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "스피커",
                                        products =
                                            listOf(
                                                SeedProduct("speaker-2ch", "2채널 PC 스피커", "USB 전원을 쓰는 책상용 2채널 스피커입니다.", 32000, 55, true, "/images/products/speaker-2ch.webp"),
                                                SeedProduct("speaker-soundbar", "모니터 사운드바", "모니터 아래에 두는 USB 사운드바입니다.", 39000, 40, true, "/images/products/speaker-soundbar.webp"),
                                                SeedProduct("speaker-bookshelf", "북쉘프 액티브 스피커", "앰프를 내장한 4인치 북쉘프 스피커 한 쌍입니다.", 159000, 10, true, "/images/products/speaker-bookshelf.webp"),
                                                SeedProduct("speaker-bt-portable", "휴대용 블루투스 스피커", "배터리로 12시간 쓰는 블루투스 스피커입니다.", 54000, 33, true, "/images/products/speaker-bt-portable.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "웹캠 · 마이크",
                                        products =
                                            listOf(
                                                SeedProduct("webcam-fhd", "FHD 웹캠", "1080p 30프레임, 가림막이 달린 웹캠입니다.", 35000, 65, true, "/images/products/webcam-fhd.webp"),
                                                SeedProduct("webcam-4k", "4K 웹캠", "자동 초점과 듀얼 마이크를 갖춘 4K 웹캠입니다.", 149000, 9, true, "/images/products/webcam-4k.webp"),
                                                SeedProduct("mic-usb-condenser", "USB 콘덴서 마이크", "받침대가 딸린 단일 지향성 USB 마이크입니다.", 69000, 28, true, "/images/products/mic-usb-condenser.webp"),
                                                SeedProduct("mic-arm", "마이크 붐 암", "책상에 고정하는 관절형 마이크 거치대입니다.", 42000, 20, true, "/images/products/mic-arm.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "모니터",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "게이밍 모니터",
                                        products =
                                            listOf(
                                                SeedProduct("mon-27-qhd-165", "27인치 QHD 165Hz 모니터", "IPS 패널, 응답 속도 1ms의 게이밍 모니터입니다.", 329000, 18, true, "/images/products/mon-27-qhd-165.webp"),
                                                SeedProduct("mon-24-fhd-144", "24인치 FHD 144Hz 모니터", "입문용 게이밍 모니터입니다.", 169000, 30, true, "/images/products/mon-24-fhd-144.webp"),
                                                SeedProduct("mon-34-uw-curved", "34인치 울트라와이드 커브드 모니터", "21:9 비율, 1500R 곡률의 모니터입니다.", 549000, 7, true, "/images/products/mon-34-uw-curved.webp"),
                                                SeedProduct("mon-27-4k-144", "27인치 4K 144Hz 모니터", "HDR을 지원하는 고해상도 게이밍 모니터입니다.", 689000, 5, true, "/images/products/mon-27-4k-144.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "사무용 모니터",
                                        products =
                                            listOf(
                                                SeedProduct("mon-24-fhd-office", "24인치 FHD 사무용 모니터", "눈 보호 기능이 있는 75Hz IPS 모니터입니다.", 129000, 45, true, "/images/products/mon-24-fhd-office.webp"),
                                                SeedProduct("mon-27-qhd-usbc", "27인치 QHD USB-C 모니터", "USB-C 한 줄로 화면과 충전을 잇는 모니터입니다.", 359000, 16, true, "/images/products/mon-27-qhd-usbc.webp"),
                                                SeedProduct("mon-portable-15", "15.6인치 휴대용 모니터", "USB-C로 잇는 얇은 휴대용 모니터입니다.", 149000, 24, true, "/images/products/mon-portable-15.webp"),
                                                SeedProduct("mon-32-4k", "32인치 4K 모니터", "넓은 화면의 작업용 4K 모니터입니다.", 459000, 0, true, "/images/products/mon-32-4k.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "모니터 암",
                                        products =
                                            listOf(
                                                SeedProduct("arm-single", "싱글 모니터 암", "가스 스프링을 쓴 9kg 지지 모니터 암입니다.", 49000, 38, true, "/images/products/arm-single.webp"),
                                                SeedProduct("arm-dual", "듀얼 모니터 암", "모니터 두 대를 다는 가스 스프링 암입니다.", 89000, 21, true, "/images/products/arm-dual.webp"),
                                                SeedProduct("arm-laptop-tray", "노트북 거치 암", "모니터 암에 다는 노트북 받침입니다.", 29000, 26, true, "/images/products/arm-laptop-tray.webp"),
                                                SeedProduct("stand-riser", "모니터 받침대", "아래에 키보드를 넣는 알루미늄 받침대입니다.", 34000, 50, true, "/images/products/stand-riser.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "저장 · 연결",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "외장 저장 장치",
                                        products =
                                            listOf(
                                                SeedProduct("ext-ssd-1tb", "외장 SSD 1TB", "USB 3.2 Gen2, 초당 1,000MB를 읽는 외장 SSD입니다.", 119000, 42, true, "/images/products/ext-ssd-1tb.webp"),
                                                SeedProduct("ext-ssd-2tb", "외장 SSD 2TB", "충격에 강한 고무 외피의 외장 SSD입니다.", 219000, 15, true, "/images/products/ext-ssd-2tb.webp"),
                                                SeedProduct("ext-hdd-4tb", "외장 HDD 4TB", "2.5인치 휴대용 외장 하드입니다.", 139000, 27, true, "/images/products/ext-hdd-4tb.webp"),
                                                SeedProduct("usb-drive-128", "USB 메모리 128GB", "USB 3.2 금속 몸체의 USB 메모리입니다.", 15900, 150, true, "/images/products/usb-drive-128.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "허브 · 독",
                                        products =
                                            listOf(
                                                SeedProduct("hub-usbc-7in1", "USB-C 허브 7 in 1", "HDMI · USB-A 셋 · SD · PD 충전을 잇는 허브입니다.", 39000, 75, true, "/images/products/hub-usbc-7in1.webp"),
                                                SeedProduct("dock-thunderbolt", "썬더볼트 독", "모니터 두 대와 유선 랜을 잇는 데스크톱 독입니다.", 289000, 6, true, "/images/products/dock-thunderbolt.webp"),
                                                SeedProduct("hub-usb3-4port", "USB 3.0 허브 4포트", "포트마다 스위치가 달린 4포트 허브입니다.", 14900, 110, true, "/images/products/hub-usb3-4port.webp"),
                                                SeedProduct("kvm-2port", "KVM 스위치 2포트", "PC 두 대가 키보드 · 마우스 · 모니터를 나눠 쓰는 스위치입니다.", 59000, 13, true, "/images/products/kvm-2port.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "케이블",
                                        products =
                                            listOf(
                                                SeedProduct("cable-hdmi-2m", "HDMI 2.1 케이블 2m", "8K 60Hz를 지원하는 HDMI 케이블입니다.", 12900, 200, true, "/images/products/cable-hdmi-2m.webp"),
                                                SeedProduct("cable-dp-2m", "DisplayPort 1.4 케이블 2m", "QHD 165Hz에 맞는 DP 케이블입니다.", 11900, 180, true, "/images/products/cable-dp-2m.webp"),
                                                SeedProduct("cable-usbc-100w", "USB-C 케이블 100W 1m", "100W 충전과 10Gbps 전송을 지원합니다.", 9900, 250, true, "/images/products/cable-usbc-100w.webp"),
                                                SeedProduct("cable-lan-cat6-5m", "랜 케이블 CAT6 5m", "기가비트용 CAT6 랜 케이블입니다.", 5900, 300, true, "/images/products/cable-lan-cat6-5m.webp"),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            ),
            SeedCategory(
                name = "PC 부품",
                children =
                    listOf(
                        SeedCategory(
                            name = "핵심 부품",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "CPU",
                                        products =
                                            listOf(
                                                SeedProduct("cpu-6c", "데스크톱 CPU 6코어 12스레드", "사무 · 게임 겸용의 6코어 프로세서입니다. 쿨러가 들어 있습니다.", 219000, 30, true, "/images/products/cpu-6c.webp"),
                                                SeedProduct("cpu-8c", "데스크톱 CPU 8코어 16스레드", "게임에 맞춘 8코어 프로세서입니다.", 389000, 18, true, "/images/products/cpu-8c.webp"),
                                                SeedProduct("cpu-12c", "데스크톱 CPU 12코어 24스레드", "작업과 게임을 함께 하는 12코어 프로세서입니다.", 549000, 9, true, "/images/products/cpu-12c.webp"),
                                                SeedProduct("cpu-16c", "데스크톱 CPU 16코어 32스레드", "렌더링 · 컴파일용 16코어 프로세서입니다.", 799000, 4, true, "/images/products/cpu-16c.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "메인보드",
                                        products =
                                            listOf(
                                                SeedProduct("mb-matx-entry", "메인보드 mATX 보급형", "메모리 슬롯 넷, M.2 둘의 mATX 메인보드입니다.", 129000, 26, true, "/images/products/mb-matx-entry.webp"),
                                                SeedProduct("mb-atx-mid", "메인보드 ATX 중급형", "전원부 방열판과 Wi-Fi를 갖춘 ATX 메인보드입니다.", 249000, 17, true, "/images/products/mb-atx-mid.webp"),
                                                SeedProduct("mb-atx-high", "메인보드 ATX 고급형", "M.2 넷과 10기가 랜을 갖춘 ATX 메인보드입니다.", 479000, 6, true, "/images/products/mb-atx-high.webp"),
                                                SeedProduct("mb-itx", "메인보드 ITX", "작은 케이스용 미니 ITX 메인보드입니다.", 289000, 8, true, "/images/products/mb-itx.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "메모리",
                                        products =
                                            listOf(
                                                SeedProduct("ram-ddr5-16x2", "DDR5 32GB (16GB×2)", "5600MHz 방열판 메모리 두 개 묶음입니다.", 139000, 60, true, "/images/products/ram-ddr5-16x2.webp"),
                                                SeedProduct("ram-ddr5-32x2", "DDR5 64GB (32GB×2)", "6000MHz 방열판 메모리 두 개 묶음입니다.", 269000, 22, true, "/images/products/ram-ddr5-32x2.webp"),
                                                SeedProduct("ram-ddr5-rgb", "DDR5 32GB RGB (16GB×2)", "위쪽에 조명이 들어오는 메모리 두 개 묶음입니다.", 169000, 31, true, "/images/products/ram-ddr5-rgb.webp"),
                                                SeedProduct("ram-ddr4-8x2", "DDR4 16GB (8GB×2)", "3200MHz 메모리 두 개 묶음입니다.", 49000, 90, true, "/images/products/ram-ddr4-8x2.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "그래픽카드",
                                        products =
                                            listOf(
                                                SeedProduct("gpu-entry-8g", "그래픽카드 보급형 8GB", "FHD 게임에 맞춘 듀얼 팬 그래픽카드입니다.", 419000, 20, true, "/images/products/gpu-entry-8g.webp"),
                                                SeedProduct("gpu-mid-12g", "그래픽카드 중급형 12GB", "QHD 게임에 맞춘 듀얼 팬 그래픽카드입니다.", 789000, 12, true, "/images/products/gpu-mid-12g.webp"),
                                                SeedProduct("gpu-high-16g", "그래픽카드 고급형 16GB", "4K 게임에 맞춘 트리플 팬 그래픽카드입니다.", 1490000, 5, true, "/images/products/gpu-high-16g.webp"),
                                                SeedProduct("gpu-white-12g", "그래픽카드 화이트 12GB", "흰색 본체의 듀얼 팬 그래픽카드입니다.", 829000, 0, true, "/images/products/gpu-white-12g.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "저장 장치",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "SSD",
                                        products =
                                            listOf(
                                                SeedProduct("ssd-nvme-500", "NVMe SSD 500GB", "PCIe 4.0, 초당 5,000MB를 읽는 M.2 SSD입니다.", 69000, 85, true, "/images/products/ssd-nvme-500.webp"),
                                                SeedProduct("ssd-nvme-1tb", "NVMe SSD 1TB", "PCIe 4.0, 초당 7,000MB를 읽는 M.2 SSD입니다.", 119000, 70, true, "/images/products/ssd-nvme-1tb.webp"),
                                                SeedProduct("ssd-nvme-2tb", "NVMe SSD 2TB", "방열판이 붙은 PCIe 4.0 M.2 SSD입니다.", 219000, 25, true, "/images/products/ssd-nvme-2tb.webp"),
                                                SeedProduct("ssd-sata-1tb", "SATA SSD 1TB", "2.5인치 SATA SSD입니다.", 89000, 55, true, "/images/products/ssd-sata-1tb.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "HDD",
                                        products =
                                            listOf(
                                                SeedProduct("hdd-2tb", "HDD 2TB 7200RPM", "3.5인치 데스크톱용 하드디스크입니다.", 79000, 40, true, "/images/products/hdd-2tb.webp"),
                                                SeedProduct("hdd-4tb", "HDD 4TB 5400RPM", "조용한 3.5인치 보관용 하드디스크입니다.", 119000, 28, true, "/images/products/hdd-4tb.webp"),
                                                SeedProduct("hdd-8tb-nas", "NAS용 HDD 8TB", "24시간 가동에 맞춘 NAS용 하드디스크입니다.", 259000, 11, true, "/images/products/hdd-8tb-nas.webp"),
                                                SeedProduct("hdd-enclosure", "3.5인치 외장 하드 케이스", "USB 3.0으로 잇는 알루미늄 하드 케이스입니다.", 29000, 34, true, "/images/products/hdd-enclosure.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "전원 · 케이스",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "파워",
                                        products =
                                            listOf(
                                                SeedProduct("psu-600-bronze", "파워 600W 브론즈", "80PLUS 브론즈 등급의 ATX 파워입니다.", 69000, 44, true, "/images/products/psu-600-bronze.webp"),
                                                SeedProduct("psu-750-gold-mod", "파워 750W 골드 풀모듈러", "80PLUS 골드 등급, 케이블을 모두 떼는 ATX 파워입니다.", 139000, 23, true, "/images/products/psu-750-gold-mod.webp"),
                                                SeedProduct("psu-1000-plat", "파워 1000W 플래티넘", "고급 그래픽카드용 1000W ATX 파워입니다.", 289000, 7, true, "/images/products/psu-1000-plat.webp"),
                                                SeedProduct("psu-sfx-650", "SFX 파워 650W 골드", "작은 케이스용 SFX 규격 파워입니다.", 159000, 10, true, "/images/products/psu-sfx-650.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "케이스",
                                        products =
                                            listOf(
                                                SeedProduct("case-mid-mesh", "미들타워 케이스 메시", "앞면이 메시이고 팬 셋이 들어 있는 케이스입니다.", 79000, 29, true, "/images/products/case-mid-mesh.webp"),
                                                SeedProduct("case-mid-white", "미들타워 케이스 화이트", "강화유리 옆면의 흰색 케이스입니다.", 99000, 19, true, "/images/products/case-mid-white.webp"),
                                                SeedProduct("case-matx-mini", "미니타워 케이스 mATX", "책상 위에 두는 작은 mATX 케이스입니다.", 59000, 33, true, "/images/products/case-matx-mini.webp"),
                                                SeedProduct("case-itx-sff", "ITX 케이스", "10리터급 알루미늄 ITX 케이스입니다.", 179000, 6, true, "/images/products/case-itx-sff.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "냉각",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "CPU 쿨러",
                                        products =
                                            listOf(
                                                SeedProduct("cooler-tower-single", "타워형 공랭 쿨러", "히트파이프 넷, 120mm 팬 하나의 공랭 쿨러입니다.", 39000, 52, true, "/images/products/cooler-tower-single.webp"),
                                                SeedProduct("cooler-tower-dual", "듀얼 타워 공랭 쿨러", "히트파이프 여섯, 팬 둘의 대형 공랭 쿨러입니다.", 89000, 20, true, "/images/products/cooler-tower-dual.webp"),
                                                SeedProduct("cooler-aio-240", "일체형 수랭 쿨러 240mm", "240mm 라디에이터의 일체형 수랭 쿨러입니다.", 119000, 16, true, "/images/products/cooler-aio-240.webp"),
                                                SeedProduct("cooler-aio-360", "일체형 수랭 쿨러 360mm", "360mm 라디에이터의 일체형 수랭 쿨러입니다.", 189000, 8, true, "/images/products/cooler-aio-360.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "케이스 팬",
                                        products =
                                            listOf(
                                                SeedProduct("fan-120-black", "120mm 케이스 팬", "PWM으로 속도를 조절하는 120mm 팬입니다.", 9900, 160, true, "/images/products/fan-120-black.webp"),
                                                SeedProduct("fan-120-3pack", "120mm 케이스 팬 3개입", "조명이 들어오는 120mm 팬 세 개 묶음입니다.", 39000, 48, true, "/images/products/fan-120-3pack.webp"),
                                                SeedProduct("fan-140-black", "140mm 케이스 팬", "소리가 작은 140mm 팬입니다.", 14900, 95, true, "/images/products/fan-140-black.webp"),
                                                SeedProduct("fan-hub", "팬 허브 10포트", "팬 열 개를 한 단자로 잇는 PWM 허브입니다.", 12900, 0, false, "/images/products/fan-hub.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "서멀 · 소모품",
                                        products =
                                            listOf(
                                                SeedProduct("thermal-paste-4g", "서멀 구리스 4g", "열전도율이 높은 주사기형 서멀 구리스입니다.", 8900, 140, true, "/images/products/thermal-paste-4g.webp"),
                                                SeedProduct("thermal-pad", "서멀 패드 100×100mm", "두께 1.5mm의 실리콘 서멀 패드입니다.", 13900, 66, true, "/images/products/thermal-pad.webp"),
                                                SeedProduct("dust-filter", "자석 먼지 필터 120mm", "팬에 붙이는 자석식 먼지 필터입니다.", 4900, 210, true, null),
                                                SeedProduct("cable-ties", "찍찍이 케이블 타이 50개", "떼었다 붙여 다시 쓰는 찍찍이 케이블 타이입니다.", 6900, 230, true, "/images/products/cable-ties.webp"),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            ),
        )
}
