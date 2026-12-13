package com.gijun.commerce.client.demo

internal object SeedCatalog {
    val CATEGORIES: List<SeedCategory> =
        listOf(
            SeedCategory(
                name = "게이밍 기어",
                children =
                    listOf(
                        SeedCategory(
                            name = "키보드",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "풀배열 · 텐키리스",
                                        products =
                                            listOf(
                                                SeedProduct("kadenz-tkl-linear", "Takt Kadenz TKL 리니어", "Takt의 주력 기계식 키보드 Kadenz의 텐키리스 모델입니다. 공장 윤활한 리니어 스위치와 핫스왑 기판, 이중사출 PBT 키캡을 썼습니다. 분리형 USB-C 케이블로 잇고 폴링 레이트는 1,000Hz입니다.", 149000, 40, true, "/images/products/kadenz-tkl-linear.webp"),
                                                SeedProduct("kadenz-full-tactile", "Takt Kadenz 풀배열 택타일", "숫자 키패드까지 갖춘 Kadenz 풀배열 모델입니다. 걸림이 또렷한 택타일 스위치와 핫스왑 기판을 썼고, 오른쪽 위에 볼륨 다이얼과 미디어 키가 있습니다.", 169000, 25, true, "/images/products/kadenz-full-tactile.webp"),
                                                SeedProduct("metro-full", "Takt Metro 풀배열 멤브레인", "처음 쓰는 게이밍 키보드로 만든 보급 라인 Metro입니다. 조용한 멤브레인 키와 생활 방수, 단색 백라이트를 갖췄고 26키 동시 입력을 지원합니다.", 39000, 80, true, "/images/products/metro-full.webp"),
                                                SeedProduct("kadenz-tkl-wireless-tactile", "Takt Kadenz TKL 무선 택타일", "Kadenz 텐키리스의 무선 모델입니다. 2.4GHz · 블루투스 · 유선으로 잇고 걸림이 또렷한 택타일 스위치를 썼습니다. 4,000mAh 배터리로 백라이트를 켜고 60시간을 씁니다.", 189000, 22, true, "/images/products/kadenz-tkl-wireless-tactile.webp"),
                                                SeedProduct("kadenz-full-wireless-white", "Takt Kadenz 풀배열 무선 화이트", "Kadenz 풀배열의 무선 모델을 흰색으로 냈습니다. 2.4GHz · 블루투스 · 유선으로 잇고 리니어 스위치와 핫스왑 기판, 볼륨 다이얼을 갖췄습니다.", 199000, 15, true, "/images/products/kadenz-full-wireless-white.webp"),
                                                SeedProduct("metro-tkl", "Takt Metro TKL 멤브레인", "숫자 키패드를 뺀 Metro입니다. 조용한 멤브레인 방식이고 생활 방수와 흰색 백라이트를 갖췄습니다. 사무실과 공용 책상에 맞습니다.", 35000, 71, true, "/images/products/metro-tkl.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "컴팩트 키보드",
                                        products =
                                            listOf(
                                                SeedProduct("kadenz-pro-75-wireless", "Takt Kadenz Pro 75% 무선", "Kadenz의 고급 모델입니다. 알루미늄 상판의 75% 배열에 자석축을 써서 입력 지점을 0.1mm 단위로 정하고 래피드 트리거를 지원합니다. 2.4GHz · 블루투스 · 유선 세 가지로 잇고 2.4GHz에서 폴링 레이트는 4,000Hz입니다.", 259000, 14, true, "/images/products/kadenz-pro-75-wireless.webp"),
                                                SeedProduct("kadenz-mini-60", "Takt Kadenz Mini 60%", "방향키와 기능 키 줄을 덜어 낸 60% 배열의 Kadenz입니다. 마우스를 넓게 쓰는 낮은 감도 사용자에게 맞습니다. 리니어 스위치와 핫스왑 기판, 분리형 USB-C 케이블을 썼습니다.", 119000, 30, true, "/images/products/kadenz-mini-60.webp"),
                                                SeedProduct("kadenz-75-wireless-white", "Takt Kadenz 75% 무선 화이트", "Kadenz의 75% 무선 모델을 흰색으로 냈습니다. 공장 윤활한 리니어 스위치와 핫스왑 기판, 흰색 이중사출 PBT 키캡을 썼고 2.4GHz · 블루투스 · 유선으로 잇습니다. 오른쪽 위에 볼륨 다이얼이 있습니다.", 179000, 20, true, "/images/products/kadenz-75-wireless-white.webp"),
                                                SeedProduct("kadenz-pro-mini-60", "Takt Kadenz Pro Mini 60%", "60% 배열의 Kadenz Pro입니다. 자석축으로 입력 지점을 0.1mm 단위로 정하고 래피드 트리거를 지원합니다. 유선 전용이고 폴링 레이트는 8,000Hz입니다. 알루미늄 케이스를 썼습니다.", 219000, 10, true, "/images/products/kadenz-pro-mini-60.webp"),
                                                SeedProduct("kadenz-65-wireless", "Takt Kadenz 65% 무선", "60%에 방향키와 오른쪽 한 줄을 더한 65% 배열의 Kadenz입니다. 2.4GHz · 블루투스 · 유선으로 잇고 리니어 스위치와 핫스왑 기판을 썼습니다.", 159000, 27, true, "/images/products/kadenz-65-wireless.webp"),
                                                SeedProduct("kadenz-mini-60-white", "Takt Kadenz Mini 60% 화이트", "Kadenz Mini 60%의 흰색 모델입니다. 61키 배열과 핫스왑 소켓, 분리형 USB-C 케이블은 같습니다.", 119000, 27, true, "/images/products/kadenz-mini-60-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "로우프로파일 키보드",
                                        products =
                                            listOf(
                                                SeedProduct("tenuto-tkl-wireless", "Takt Tenuto TKL 무선", "높이 18mm의 로우프로파일 라인 Tenuto입니다. 얕은 키 스트로크의 로우프로파일 리니어 스위치와 알루미늄 상판을 썼습니다. 2.4GHz · 블루투스로 잇고 백라이트를 끄면 한 번 충전으로 200시간을 씁니다.", 189000, 18, true, "/images/products/tenuto-tkl-wireless.webp"),
                                                SeedProduct("tenuto-75-wireless", "Takt Tenuto 75% 무선", "Tenuto의 75% 배열 모델입니다. 방향키와 기능 키 줄을 남기고 폭을 줄였습니다. 로우프로파일 리니어 스위치를 썼고 2.4GHz · 블루투스로 잇습니다. 무게는 480g입니다.", 169000, 21, true, "/images/products/tenuto-75-wireless.webp"),
                                                SeedProduct("tenuto-full-wireless", "Takt Tenuto 풀배열 무선", "숫자 키패드까지 갖춘 Tenuto입니다. 높이 18mm의 알루미늄 상판에 로우프로파일 리니어 스위치를 썼고 2.4GHz · 블루투스로 세 대까지 바꿔 가며 잇습니다.", 209000, 12, true, "/images/products/tenuto-full-wireless.webp"),
                                                SeedProduct("tenuto-tkl-wireless-white", "Takt Tenuto TKL 무선 화이트", "Tenuto 텐키리스의 흰색 모델입니다. 은색 알루미늄 상판에 흰색 로우프로파일 키캡을 올렸고 2.4GHz · 블루투스 연결과 배터리 시간은 같습니다.", 189000, 13, true, "/images/products/tenuto-tkl-wireless-white.webp"),
                                                SeedProduct("tenuto-pro-75", "Takt Tenuto Pro 75% 무선", "Tenuto의 고급 모델입니다. 로우프로파일 자석축으로 입력 지점을 0.1mm 단위로 정하고 래피드 트리거를 지원합니다. 높이 16mm의 알루미늄 통판 케이스이고 2.4GHz에서 폴링 레이트는 4,000Hz입니다.", 249000, 9, true, "/images/products/tenuto-pro-75.webp"),
                                                SeedProduct("tenuto-75-wireless-white", "Takt Tenuto 75% 무선 화이트", "Tenuto 75% 무선의 흰색 모델입니다. 로우프로파일 스위치와 2.4GHz · 블루투스 연결, 알루미늄 상판은 같습니다.", 169000, 22, true, "/images/products/tenuto-75-wireless-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "마우스",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "대칭형 마우스",
                                        products =
                                            listOf(
                                                SeedProduct("akzent-wireless", "Takt Akzent 무선", "58g의 초경량 대칭형 마우스 Akzent입니다. 26,000DPI 광학 센서와 광 스위치를 썼고 2.4GHz 무선에서 폴링 레이트는 1,000Hz입니다. 한 번 충전으로 90시간을 씁니다.", 119000, 45, true, "/images/products/akzent-wireless.webp"),
                                                SeedProduct("akzent-pro-8k", "Takt Akzent Pro 무선 8K", "Akzent의 대회용 모델입니다. 무게를 49g까지 줄이고 폴링 레이트 8,000Hz 동글을 함께 넣었습니다. 35,000DPI 센서와 광 스위치, PTFE 피트를 썼습니다.", 189000, 12, true, "/images/products/akzent-pro-8k.webp"),
                                                SeedProduct("auftakt-wired", "Takt Auftakt 유선", "보급 라인 Auftakt의 유선 대칭형 마우스입니다. 12,000DPI 센서와 버튼 여섯 개, 부드러운 파라코드 케이블을 갖췄고 무게는 69g입니다.", 29000, 120, true, "/images/products/auftakt-wired.webp"),
                                                SeedProduct("akzent-wireless-white", "Takt Akzent 무선 화이트", "Akzent 무선을 흰색으로 냈습니다. 58g의 무게와 26,000DPI 센서, 광 스위치, 90시간 배터리는 같습니다.", 119000, 30, true, "/images/products/akzent-wireless-white.webp"),
                                                SeedProduct("akzent-mini-wireless", "Takt Akzent Mini 무선", "Akzent의 셸을 줄인 작은 손 · 손끝 그립용 모델입니다. 길이 116mm, 무게 51g이고 26,000DPI 센서와 광 스위치를 썼습니다.", 109000, 33, true, "/images/products/akzent-mini-wireless.webp"),
                                                SeedProduct("auftakt-wireless", "Takt Auftakt 무선", "Auftakt의 무선 모델입니다. 2.4GHz 동글로 잇고 AA 건전지 하나로 300시간을 씁니다. 무게는 건전지를 넣어 82g입니다.", 45000, 64, true, "/images/products/auftakt-wireless.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "인체공학 마우스",
                                        products =
                                            listOf(
                                                SeedProduct("synkope-wireless", "Takt Synkope 무선", "오른손에 맞춘 인체공학 라인 Synkope입니다. 엄지 받침과 사이드 버튼 다섯 개, 틸트 휠이 있고 26,000DPI 센서를 썼습니다. 2.4GHz · 블루투스로 잇습니다.", 129000, 28, true, "/images/products/synkope-wireless.webp"),
                                                SeedProduct("synkope-wired", "Takt Synkope 유선", "Synkope의 유선 모델입니다. 같은 오른손 인체공학 셸에 20,000DPI 센서와 파라코드 케이블을 달았습니다. 배터리가 없어 82g입니다.", 69000, 50, true, "/images/products/synkope-wired.webp"),
                                                SeedProduct("synkope-pro-wireless", "Takt Synkope Pro 무선", "Synkope의 고급 모델입니다. 같은 오른손 셸에서 무게를 63g까지 줄이고 35,000DPI 센서와 광 스위치를 넣었습니다. 폴링 레이트는 4,000Hz이고 한 번 충전으로 95시간을 씁니다.", 179000, 10, true, "/images/products/synkope-pro-wireless.webp"),
                                                SeedProduct("synkope-mini-wireless", "Takt Synkope Mini 무선", "Synkope의 셸을 열에 하나쯤 줄인 작은 손용 모델입니다. 길이 115mm, 무게 68g이고 26,000DPI 센서와 사이드 버튼 두 개를 갖췄습니다. 2.4GHz · 블루투스로 잇습니다.", 109000, 26, true, "/images/products/synkope-mini-wireless.webp"),
                                                SeedProduct("synkope-vertical-wireless", "Takt Synkope 버티컬 무선", "손목을 57도로 세워 쥐는 버티컬 모델입니다. 오래 쓰는 작업과 느린 게임에 맞습니다. 2.4GHz · 블루투스로 잇고 사이드 버튼 두 개와 DPI 버튼이 있습니다.", 99000, 21, true, "/images/products/synkope-vertical-wireless.webp"),
                                                SeedProduct("synkope-wireless-white", "Takt Synkope 무선 화이트", "Synkope 무선의 흰색 모델입니다. 오른손에 맞춘 모양과 26K 센서, 무게 68g은 같습니다.", 129000, 31, true, "/images/products/synkope-wireless-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "마우스패드",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "천 패드",
                                        products =
                                            listOf(
                                                SeedProduct("fermate-cloth-m", "Takt Fermate 천 패드 M", "마우스패드 라인 Fermate의 360×300mm 천 패드입니다. 미끄러짐과 멈춤의 균형을 잡은 표면에 두께 3mm, 가장자리는 박음질로 마감했습니다.", 19000, 150, true, "/images/products/fermate-cloth-m.webp"),
                                                SeedProduct("fermate-cloth-xxl", "Takt Fermate 천 패드 XXL", "키보드까지 올리는 940×410mm 장패드입니다. M과 같은 표면이고 두께는 4mm, 바닥은 미끄럼 방지 고무입니다.", 39000, 90, true, "/images/products/fermate-cloth-xxl.webp"),
                                                SeedProduct("fermate-cloth-l", "Takt Fermate 천 패드 L", "450×400mm의 천 패드입니다. M과 같은 표면이고 낮은 감도로 넓게 움직이는 사용자에게 맞습니다. 두께 3mm, 가장자리는 박음질로 마감했습니다.", 27000, 110, true, "/images/products/fermate-cloth-l.webp"),
                                                SeedProduct("fermate-cloth-xxl-gray", "Takt Fermate 천 패드 XXL 그레이", "940×410mm 장패드의 회색 모델입니다. 표면과 두께 4mm, 미끄럼 방지 고무 바닥은 같습니다. 화이트 키보드 · 마우스와 맞춥니다.", 39000, 58, true, "/images/products/fermate-cloth-xxl-gray.webp"),
                                                SeedProduct("fermate-cloth-m-control", "Takt Fermate 천 패드 M 컨트롤", "표면을 거칠게 짜서 멈춤을 높인 컨트롤 타입 천 패드입니다. 360×300mm, 두께 4mm이고 가장자리는 박음질로 마감했습니다.", 22000, 84, true, "/images/products/fermate-cloth-m-control.webp"),
                                                SeedProduct("fermate-cloth-l-gray", "Takt Fermate 천 패드 L 그레이", "Fermate 천 패드 L의 회색 모델입니다. 450×400mm 크기와 두께 4mm, 마감한 테두리는 같습니다.", 27000, 58, true, "/images/products/fermate-cloth-l-gray.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "하드 · 유리 패드",
                                        products =
                                            listOf(
                                                SeedProduct("fermate-glass", "Takt Fermate 글라스", "미세하게 식각한 강화유리 패드입니다. 490×420mm, 두께 3.5mm이고 표면이 닳지 않아 미끄러짐이 일정합니다. PTFE 피트와 함께 쓰는 것을 권합니다.", 99000, 8, true, "/images/products/fermate-glass.webp"),
                                                SeedProduct("fermate-hard", "Takt Fermate 하드 패드", "미세한 요철을 낸 폴리카보네이트 하드 패드입니다. 450×400mm, 두께 2mm이고 천 패드보다 빠르게 미끄러집니다. 물로 닦아 씁니다.", 35000, 36, true, "/images/products/fermate-hard.webp"),
                                                SeedProduct("fermate-glass-white", "Takt Fermate 글라스 화이트", "Fermate 글라스의 흰색 모델입니다. 490×420mm, 두께 3.5mm의 식각 강화유리이고 바닥 전체가 미끄럼 방지 실리콘입니다.", 105000, 5, true, "/images/products/fermate-glass-white.webp"),
                                                SeedProduct("fermate-aluminum", "Takt Fermate 알루미늄 패드", "양면을 다르게 가공한 알루미늄 패드입니다. 한 면은 빠르게, 다른 면은 거칠게 미끄러집니다. 350×270mm, 두께 2mm이고 모서리를 둥글게 깎았습니다.", 59000, 20, true, "/images/products/fermate-aluminum.webp"),
                                                SeedProduct("fermate-glass-m", "Takt Fermate 글라스 M", "Fermate 글라스를 400×350mm로 줄인 모델입니다. 같은 식각 강화유리이고 책상이 좁은 자리에 맞습니다.", 79000, 12, true, "/images/products/fermate-glass-m.webp"),
                                                SeedProduct("fermate-hard-xl", "Takt Fermate 하드 패드 XL", "Fermate 하드 패드를 490×420mm로 키웠습니다. 미세한 요철을 낸 폴리카보네이트 표면이고 바닥은 고무입니다. 낮은 감도로 크게 움직이는 손에 맞습니다.", 49000, 19, true, "/images/products/fermate-hard-xl.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "컨트롤러",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "게임패드",
                                        products =
                                            listOf(
                                                SeedProduct("rondo-wireless", "Takt Rondo 무선", "PC와 모바일에 쓰는 무선 게임패드 Rondo입니다. 홀 효과 스틱이라 쏠림이 생기지 않고, 2.4GHz · 블루투스 · 유선으로 잇습니다. 한 번 충전으로 30시간을 씁니다.", 79000, 35, true, "/images/products/rondo-wireless.webp"),
                                                SeedProduct("rondo-pro", "Takt Rondo Pro 무선", "Rondo의 고급 모델입니다. 홀 효과 스틱과 트리거, 뒷면 패들 네 개, 트리거 스톱을 갖췄고 충전 거치대가 들어 있습니다. 폴링 레이트는 1,000Hz입니다.", 179000, 0, true, "/images/products/rondo-pro.webp"),
                                                SeedProduct("rondo-wired", "Takt Rondo 유선", "Rondo의 유선 모델입니다. 같은 홀 효과 스틱을 쓰고 배터리가 없어 가볍습니다. 분리형 USB-C 케이블 3m가 들어 있고 폴링 레이트는 1,000Hz입니다.", 45000, 60, true, "/images/products/rondo-wired.webp"),
                                                SeedProduct("rondo-wireless-white", "Takt Rondo 무선 화이트", "Rondo 무선의 흰색 모델입니다. 홀 효과 스틱과 2.4GHz · 블루투스 · 유선 연결, 30시간 배터리는 같습니다.", 79000, 24, true, "/images/products/rondo-wireless-white.webp"),
                                                SeedProduct("rondo-mobile", "Takt Rondo 모바일", "스마트폰을 가운데에 끼워 쓰는 게임패드입니다. USB-C로 바로 꽂아 지연이 없고 홀 효과 스틱과 트리거를 썼습니다. 폰을 끼운 채로 충전합니다.", 99000, 19, true, "/images/products/rondo-mobile.webp"),
                                                SeedProduct("rondo-wired-white", "Takt Rondo 유선 화이트", "Rondo 유선의 흰색 모델입니다. 홀 이펙트 스틱과 3m 분리형 케이블, 3.5mm 단자는 같습니다.", 45000, 42, true, "/images/products/rondo-wired-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "키패드 · 매크로 패드",
                                        products =
                                            listOf(
                                                SeedProduct("kadenz-pad-12", "Takt Kadenz Pad 12키", "Kadenz와 같은 스위치를 쓴 12키 매크로 패드입니다. 다이얼 두 개와 핫스왑 기판을 갖췄고 키마다 매크로와 레이어를 정합니다.", 59000, 22, true, "/images/products/kadenz-pad-12.webp"),
                                                SeedProduct("kadenz-pad-numpad", "Takt Kadenz Pad 넘버 17키", "텐키리스와 컴팩트 키보드 옆에 두는 17키 숫자 패드입니다. Kadenz와 같은 스위치와 핫스왑 기판을 썼고 USB-C로 잇습니다. 키보드의 왼쪽에 두고 쓸 수도 있습니다.", 49000, 30, true, "/images/products/kadenz-pad-numpad.webp"),
                                                SeedProduct("kadenz-pad-left", "Takt Kadenz Pad 왼손 23키", "왼손만으로 조작하는 게이밍 키패드입니다. Kadenz와 같은 스위치의 23키에 엄지 스틱과 손목 받침을 붙였습니다. 키마다 매크로와 레이어를 정합니다.", 99000, 15, true, "/images/products/kadenz-pad-left.webp"),
                                                SeedProduct("kadenz-pad-dial", "Takt Kadenz Pad 다이얼", "큰 알루미늄 다이얼 하나와 키 다섯 개를 둔 조작 패드입니다. 다이얼로 음량 · 확대 · 타임라인을 돌리고 키마다 매크로를 정합니다. 방송과 영상 편집에 맞습니다.", 69000, 18, true, "/images/products/kadenz-pad-dial.webp"),
                                                SeedProduct("kadenz-pad-24", "Takt Kadenz Pad 24키", "여섯 줄 네 칸의 24키 매크로 패드입니다. Kadenz와 같은 스위치와 핫스왑 기판을 썼고 레이어 네 개를 오갑니다.", 79000, 20, true, "/images/products/kadenz-pad-24.webp"),
                                                SeedProduct("kadenz-pad-12-white", "Takt Kadenz Pad 12키 화이트", "Kadenz Pad 12키의 흰색 모델입니다. 핫스왑 소켓과 다이얼 하나, 키마다 넣는 매크로는 같습니다.", 59000, 36, true, "/images/products/kadenz-pad-12-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            ),
            SeedCategory(
                name = "오디오 · 스트리밍",
                children =
                    listOf(
                        SeedCategory(
                            name = "헤드셋",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "무선 헤드셋",
                                        products =
                                            listOf(
                                                SeedProduct("resonanz-wireless", "Takt Resonanz 무선", "Takt의 주력 헤드셋 Resonanz입니다. 50mm 드라이버와 분리형 단일 지향성 마이크를 썼고 2.4GHz · 블루투스를 동시에 잇습니다. 무게 290g, 한 번 충전으로 70시간을 씁니다.", 189000, 26, true, "/images/products/resonanz-wireless.webp"),
                                                SeedProduct("resonanz-pro", "Takt Resonanz Pro 무선 ANC", "Resonanz의 고급 모델입니다. 능동 소음 차단과 주변 소리 듣기, 교체형 배터리 두 개와 충전 베이스를 갖췄습니다. 2.4GHz · 블루투스 · 3.5mm 유선으로 잇습니다.", 329000, 9, true, "/images/products/resonanz-pro.webp"),
                                                SeedProduct("resonanz-wireless-white", "Takt Resonanz 무선 화이트", "Resonanz 무선을 흰색으로 냈습니다. 50mm 드라이버와 분리형 마이크, 2.4GHz · 블루투스 동시 연결은 같고 이어 쿠션은 회색 패브릭입니다.", 189000, 17, true, "/images/products/resonanz-wireless-white.webp"),
                                                SeedProduct("resonanz-pro-white", "Takt Resonanz Pro 무선 ANC 화이트", "Resonanz Pro의 흰색 모델입니다. 능동 소음 차단과 교체형 배터리 두 개, 충전 베이스는 같고 이어 쿠션은 회색 인조 가죽입니다.", 329000, 6, true, "/images/products/resonanz-pro-white.webp"),
                                                SeedProduct("resonanz-open-wireless", "Takt Resonanz 오픈형 무선", "이어컵 뒤를 연 오픈형 Resonanz입니다. 소리가 넓게 퍼지고 귀가 덜 답답합니다. 밖으로 소리가 새므로 조용한 방에서 쓰는 것을 권합니다. 2.4GHz · 블루투스로 잇습니다.", 219000, 10, true, "/images/products/resonanz-open-wireless.webp"),
                                                SeedProduct("resonanz-wireless-gray", "Takt Resonanz 무선 그레이", "Resonanz 무선의 회색 모델입니다. 50mm 드라이버와 2.4GHz · 블루투스 동시 연결, 70시간 배터리는 같습니다.", 189000, 17, true, "/images/products/resonanz-wireless-gray.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "유선 헤드셋",
                                        products =
                                            listOf(
                                                SeedProduct("oktave-wired", "Takt Oktave 유선", "보급 라인 Oktave의 3.5mm 유선 헤드셋입니다. 40mm 드라이버와 접이식 마이크를 썼고 무게는 240g입니다. PC와 콘솔, 휴대 기기에 그대로 꽂아 씁니다.", 59000, 70, true, "/images/products/oktave-wired.webp"),
                                                SeedProduct("oktave-usb-71", "Takt Oktave USB 7.1", "USB 사운드 카드가 들어 있는 Oktave입니다. 가상 7.1 채널과 마이크 소음 억제를 지원하고 케이블의 리모컨으로 음량과 마이크를 조절합니다.", 79000, 44, true, "/images/products/oktave-usb-71.webp"),
                                                SeedProduct("oktave-wired-white", "Takt Oktave 유선 화이트", "Oktave 유선의 흰색 모델입니다. 40mm 드라이버와 접이식 마이크, 3.5mm 단자는 같습니다.", 59000, 52, true, "/images/products/oktave-wired-white.webp"),
                                                SeedProduct("oktave-usb-71-white", "Takt Oktave USB 7.1 화이트", "Oktave USB 7.1의 흰색 모델입니다. USB 사운드 카드와 가상 7.1 채널, 마이크 소음 억제, 케이블의 리모컨은 같습니다.", 79000, 31, true, "/images/products/oktave-usb-71-white.webp"),
                                                SeedProduct("oktave-wired-gray", "Takt Oktave 유선 그레이", "Oktave 유선의 회색 모델입니다. 40mm 드라이버와 접이식 마이크, 3.5mm 단자는 같습니다.", 59000, 37, true, "/images/products/oktave-wired-gray.webp"),
                                                SeedProduct("oktave-usb-71-gray", "Takt Oktave USB 7.1 그레이", "Oktave USB 7.1의 회색 모델입니다. 가상 7.1 채널과 케이블의 음량 · 음소거 리모컨, 탈착식 마이크는 같습니다.", 79000, 24, true, "/images/products/oktave-usb-71-gray.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "게이밍 이어폰",
                                        products =
                                            listOf(
                                                SeedProduct("motiv-wireless", "Takt Motiv 무선 이어폰", "지연이 낮은 2.4GHz USB-C 동글을 함께 넣은 무선 이어폰 Motiv입니다. 블루투스로도 잇고 능동 소음 차단을 지원합니다. 케이스를 포함해 30시간을 씁니다.", 139000, 32, true, "/images/products/motiv-wireless.webp"),
                                                SeedProduct("motiv-wired-usbc", "Takt Motiv 유선 USB-C", "USB-C에 바로 꽂는 유선 이어폰입니다. 10mm 드라이버와 케이블의 마이크 · 리모컨을 갖췄고 지연이 없습니다. 휴대용 게임기와 휴대 기기에 맞습니다.", 39000, 75, true, "/images/products/motiv-wired-usbc.webp"),
                                                SeedProduct("motiv-pro-wireless", "Takt Motiv Pro 무선 이어폰", "Motiv의 고급 모델입니다. 드라이버를 둘로 나눠 넣었고 능동 소음 차단이 귀 모양에 맞춰 조절됩니다. 2.4GHz 동글과 블루투스를 동시에 잇고 케이스는 무선 충전을 지원합니다.", 199000, 11, true, "/images/products/motiv-pro-wireless.webp"),
                                                SeedProduct("motiv-wireless-white", "Takt Motiv 무선 이어폰 화이트", "Motiv 무선 이어폰의 흰색 모델입니다. 2.4GHz USB-C 동글과 블루투스, 능동 소음 차단, 케이스를 포함한 30시간 배터리는 같습니다.", 139000, 23, true, "/images/products/motiv-wireless-white.webp"),
                                                SeedProduct("motiv-wired-35", "Takt Motiv 유선 3.5mm", "3.5mm 단자에 꽂는 유선 이어폰입니다. 10mm 드라이버와 케이블의 마이크 · 리모컨을 갖췄습니다. 게임패드의 단자에 바로 꽂아 씁니다.", 29000, 96, true, "/images/products/motiv-wired-35.webp"),
                                                SeedProduct("motiv-pro-wireless-white", "Takt Motiv Pro 무선 이어폰 화이트", "Motiv Pro 무선의 흰색 모델입니다. 듀얼 드라이버와 2.4GHz 동글, 노이즈 캔슬링, 충전 케이스는 같습니다.", 199000, 13, true, "/images/products/motiv-pro-wireless-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "스피커",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "PC 스피커",
                                        products =
                                            listOf(
                                                SeedProduct("akkord-2ch", "Takt Akkord 2.0", "책상 위에 두는 2채널 스피커 Akkord입니다. 3인치 풀레인지 드라이버와 뒷면 패시브 라디에이터를 썼고 USB-C · 블루투스 · 3.5mm로 잇습니다.", 119000, 20, true, "/images/products/akkord-2ch.webp"),
                                                SeedProduct("akkord-mini", "Takt Akkord Mini 2.0", "한 손에 들어오는 작은 2채널 스피커입니다. 2인치 드라이버를 썼고 USB-C 케이블 하나로 전원과 소리를 잇습니다. 앞면 다이얼로 음량을 조절합니다.", 59000, 46, true, "/images/products/akkord-mini.webp"),
                                                SeedProduct("akkord-2ch-white", "Takt Akkord 2.0 화이트", "Akkord 2.0을 흰색으로 냈습니다. 3인치 풀레인지 드라이버와 뒷면 패시브 라디에이터, USB-C · 블루투스 · 3.5mm 연결은 같고 그릴은 회색 패브릭입니다.", 119000, 14, true, "/images/products/akkord-2ch-white.webp"),
                                                SeedProduct("akkord-21", "Takt Akkord 2.1", "Akkord 2.0에 5.25인치 서브우퍼를 더한 2.1채널 구성입니다. 서브우퍼는 책상 아래에 두고 음량과 저음은 오른쪽 스피커의 다이얼로 조절합니다. USB-C · 블루투스 · 3.5mm로 잇습니다.", 189000, 11, true, "/images/products/akkord-21.webp"),
                                                SeedProduct("akkord-mini-white", "Takt Akkord Mini 2.0 화이트", "Akkord Mini 2.0의 흰색 모델입니다. 2인치 드라이버와 USB-C 케이블 하나로 잇는 것, 앞면 다이얼은 같습니다.", 59000, 29, true, "/images/products/akkord-mini-white.webp"),
                                                SeedProduct("akkord-21-white", "Takt Akkord 2.1 화이트", "Akkord 2.1의 흰색 모델입니다. 위성 스피커 둘과 5.25인치 서브우퍼, 유선 리모컨은 같습니다.", 189000, 9, true, "/images/products/akkord-21-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "사운드바",
                                        products =
                                            listOf(
                                                SeedProduct("akkord-bar", "Takt Akkord Bar", "모니터 아래에 놓는 길이 500mm의 사운드바입니다. 풀레인지 드라이버 두 개와 패시브 라디에이터 두 개를 썼고 USB-C 케이블 하나로 전원과 소리를 잇습니다.", 149000, 16, true, "/images/products/akkord-bar.webp"),
                                                SeedProduct("akkord-bar-pro", "Takt Akkord Bar Pro", "무선 서브우퍼가 딸린 Akkord Bar의 고급 모델입니다. 길이 600mm에 드라이버 네 개를 넣었고 USB-C · 블루투스 · 광 입력으로 잇습니다.", 249000, 6, true, "/images/products/akkord-bar-pro.webp"),
                                                SeedProduct("akkord-bar-mini", "Takt Akkord Bar Mini", "길이 400mm의 작은 사운드바입니다. 24인치 모니터 아래에 맞고 USB-C 케이블 하나로 전원과 소리를 잇습니다. 오른쪽 끝의 다이얼로 음량을 조절합니다.", 89000, 28, true, "/images/products/akkord-bar-mini.webp"),
                                                SeedProduct("akkord-bar-white", "Takt Akkord Bar 화이트", "Akkord Bar의 흰색 모델입니다. 길이 500mm, 풀레인지 드라이버 둘과 패시브 라디에이터 둘, USB-C 케이블 하나로 잇는 것은 같고 그릴은 회색 패브릭입니다.", 149000, 13, true, "/images/products/akkord-bar-white.webp"),
                                                SeedProduct("akkord-bar-mini-white", "Takt Akkord Bar Mini 화이트", "Akkord Bar Mini의 흰색 모델입니다. 길이 400mm와 USB-C 연결, 오른쪽 끝의 음량 다이얼은 같습니다.", 89000, 18, true, "/images/products/akkord-bar-mini-white.webp"),
                                                SeedProduct("akkord-bar-pro-white", "Takt Akkord Bar Pro 화이트", "Akkord Bar Pro의 흰색 모델입니다. 무선 서브우퍼와 가상 서라운드, USB-C · 블루투스 연결은 같습니다.", 249000, 6, true, "/images/products/akkord-bar-pro-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "마이크",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "USB 마이크",
                                        products =
                                            listOf(
                                                SeedProduct("arie-usb", "Takt Arie USB", "방송과 음성 대화에 쓰는 USB 콘덴서 마이크 Arie입니다. 단일 지향성 캡슐에 24비트 96kHz로 녹음하고, 터치 음소거와 게인 다이얼, 헤드폰 모니터 단자가 있습니다.", 129000, 24, true, "/images/products/arie-usb.webp"),
                                                SeedProduct("arie-mini", "Takt Arie Mini", "책상을 덜 차지하는 작은 Arie입니다. 단일 지향성 캡슐과 터치 음소거를 갖췄고 기울기를 조절하는 받침대가 달려 있습니다.", 59000, 48, true, "/images/products/arie-mini.webp"),
                                                SeedProduct("arie-pro", "Takt Arie Pro", "Arie의 고급 모델입니다. 다이내믹 캡슐이라 방 안의 소음을 덜 줍고, USB-C와 XLR을 함께 갖춰 오디오 인터페이스에도 잇습니다. 터치 음소거와 헤드폰 모니터 단자가 있습니다.", 219000, 8, true, "/images/products/arie-pro.webp"),
                                                SeedProduct("arie-usb-white", "Takt Arie USB 화이트", "Arie USB의 흰색 모델입니다. 단일 지향성 캡슐과 24비트 96kHz 녹음, 터치 음소거와 게인 다이얼, 헤드폰 모니터 단자는 같습니다.", 129000, 16, true, "/images/products/arie-usb-white.webp"),
                                                SeedProduct("arie-mini-white", "Takt Arie Mini 화이트", "Arie Mini의 흰색 모델입니다. 단일 지향성 캡슐과 터치 음소거, 기울기를 조절하는 받침대는 같습니다.", 59000, 33, true, "/images/products/arie-mini-white.webp"),
                                                SeedProduct("arie-pro-white", "Takt Arie Pro 화이트", "Arie Pro의 흰색 모델입니다. 1인치 콘덴서 캡슐과 네 가지 지향성, 쇼크 마운트, 게인 다이얼은 같습니다.", 219000, 8, true, "/images/products/arie-pro-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "마이크 암 · 액세서리",
                                        products =
                                            listOf(
                                                SeedProduct("arie-boom-arm", "Takt Arie 붐 암", "모니터 아래로 낮게 지나가는 로우프로파일 붐 암입니다. 책상에 클램프로 고정하고 케이블을 암 안쪽 홈에 숨깁니다. 1kg까지 버팁니다.", 69000, 19, true, "/images/products/arie-boom-arm.webp"),
                                                SeedProduct("arie-pop-filter", "Takt Arie 팝 필터", "Arie USB와 Arie Mini에 끼우는 이중 메시 팝 필터입니다. 파열음을 줄이고 도구 없이 끼웠다 뺍니다.", 15000, 88, true, "/images/products/arie-pop-filter.webp"),
                                                SeedProduct("arie-shock-mount", "Takt Arie 쇼크 마운트", "책상의 진동이 마이크로 넘어오지 않게 하는 쇼크 마운트입니다. Arie USB와 Arie Pro에 맞고 붐 암의 표준 나사에 답니다.", 25000, 36, true, "/images/products/arie-shock-mount.webp"),
                                                SeedProduct("arie-desk-stand", "Takt Arie 데스크 스탠드", "무게추가 든 받침과 높이를 조절하는 기둥으로 된 마이크 스탠드입니다. 붐 암을 달기 어려운 책상에서 Arie를 입 높이까지 올립니다. 표준 나사를 씁니다.", 29000, 44, true, "/images/products/arie-desk-stand.webp"),
                                                SeedProduct("arie-boom-arm-white", "Takt Arie 붐 암 화이트", "로우프로파일 붐 암의 흰색 모델입니다. 책상 클램프와 케이블을 숨기는 홈, 1kg까지 버티는 것은 같습니다.", 69000, 12, true, "/images/products/arie-boom-arm-white.webp"),
                                                SeedProduct("arie-pop-filter-foam", "Takt Arie 폼 윈드스크린", "마이크 머리에 씌우는 폼 윈드스크린 두 개입니다. 숨소리와 파열음을 줄입니다. Arie USB와 Arie Mini에 맞습니다.", 9900, 88, true, "/images/products/arie-pop-filter-foam.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "웹캠 · 조명",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "웹캠",
                                        products =
                                            listOf(
                                                SeedProduct("blende-fhd", "Takt Blende FHD 60", "1080p 60프레임으로 찍는 웹캠 Blende입니다. 자동 초점과 물리 가림막, 소음 억제 마이크 두 개를 갖췄고 모니터 위나 삼각대에 답니다.", 89000, 38, true, "/images/products/blende-fhd.webp"),
                                                SeedProduct("blende-4k", "Takt Blende Pro 4K", "Blende의 고급 모델입니다. 1/1.8인치 센서로 4K 30프레임 · 1080p 60프레임을 찍고 어두운 방에서도 노이즈가 적습니다. HDR과 물리 가림막을 갖췄습니다.", 219000, 7, true, "/images/products/blende-4k.webp"),
                                                SeedProduct("blende-mini", "Takt Blende Mini FHD", "1080p 30프레임으로 찍는 작은 웹캠입니다. 고정 초점과 물리 가림막, 마이크 하나를 갖췄습니다. 노트북 화면 위에도 가볍게 얹습니다.", 59000, 62, true, "/images/products/blende-mini.webp"),
                                                SeedProduct("blende-fhd-white", "Takt Blende FHD 60 화이트", "Blende FHD 60의 흰색 모델입니다. 1080p 60프레임, 자동 초점, 물리 가림막, 마이크 두 개는 같습니다.", 89000, 27, true, "/images/products/blende-fhd-white.webp"),
                                                SeedProduct("blende-4k-white", "Takt Blende Pro 4K 화이트", "Blende Pro 4K의 흰색 모델입니다. 1/1.8인치 센서와 4K 30프레임 · 1080p 60프레임, HDR, 물리 가림막은 같습니다.", 219000, 5, true, "/images/products/blende-4k-white.webp"),
                                                SeedProduct("blende-mini-white", "Takt Blende Mini FHD 화이트", "Blende Mini FHD의 흰색 모델입니다. 1080p 30프레임과 고정 초점, 내장 마이크, 클립형 받침은 같습니다.", 59000, 34, true, "/images/products/blende-mini-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "방송 조명",
                                        products =
                                            listOf(
                                                SeedProduct("blende-ring-light", "Takt Blende 링 라이트", "웹캠을 가운데에 두고 쓰는 지름 25cm의 링 라이트입니다. 밝기 열 단계, 색온도 세 단계를 조절하고 USB로 전원을 받습니다. 책상 삼각대가 들어 있습니다.", 49000, 34, true, "/images/products/blende-ring-light.webp"),
                                                SeedProduct("blende-key-light", "Takt Blende 키 라이트", "얼굴을 고르게 비추는 방송용 LED 패널입니다. 밝기는 1,400루멘까지, 색온도는 2,900K에서 7,000K까지 조절하고 책상 클램프 폴이 들어 있습니다.", 129000, 0, false, "/images/products/blende-key-light.webp"),
                                                SeedProduct("blende-light-bar", "Takt Blende 모니터 라이트 바", "모니터 위에 얹어 책상만 비추는 길이 450mm의 라이트 바입니다. 화면에 빛이 비치지 않게 각도를 잡았고 밝기와 색온도를 터치로 조절합니다. USB로 전원을 받습니다.", 69000, 40, true, "/images/products/blende-light-bar.webp"),
                                                SeedProduct("blende-light-strip", "Takt Blende 라이트 스트립 2m", "모니터나 책상 뒤에 붙이는 길이 2m의 LED 스트립입니다. 색과 밝기를 리모컨으로 고르고 USB로 전원을 받습니다. 가위로 잘라 길이를 맞춥니다.", 35000, 66, true, "/images/products/blende-light-strip.webp"),
                                                SeedProduct("blende-key-light-mini", "Takt Blende 키 라이트 Mini", "손바닥만 한 방송용 LED 패널입니다. 밝기는 800루멘까지, 색온도는 2,900K에서 7,000K까지 조절합니다. 책상에 세우는 짧은 받침이 들어 있고 USB-C로 전원을 받습니다.", 79000, 23, true, "/images/products/blende-key-light-mini.webp"),
                                                SeedProduct("blende-ring-light-mini", "Takt Blende 링 라이트 Mini", "지름 15cm의 작은 링 라이트입니다. 모니터 위에 물리는 클립이 달려 있고 밝기 세 단계와 색온도 세 단계를 고릅니다. USB-A로 전원을 받습니다.", 29000, 52, true, "/images/products/blende-ring-light-mini.webp"),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            ),
            SeedCategory(
                name = "액세서리",
                children =
                    listOf(
                        SeedCategory(
                            name = "키보드 액세서리",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "키캡 · 스위치",
                                        products =
                                            listOf(
                                                SeedProduct("coda-keycap-pbt", "Takt Coda PBT 키캡 세트", "액세서리 라인 Coda의 이중사출 PBT 키캡 세트입니다. 134키 구성이라 60%부터 풀배열까지 맞고 백라이트가 글자로 비칩니다.", 39000, 60, true, "/images/products/coda-keycap-pbt.webp"),
                                                SeedProduct("coda-switch-linear-36", "Takt Coda 리니어 스위치 36개", "Kadenz에 들어가는 것과 같은 공장 윤활 리니어 스위치 36개입니다. 5핀이고 핫스왑 기판에 그대로 꽂습니다. 입력 압력은 45g입니다.", 24000, 85, true, "/images/products/coda-switch-linear-36.webp"),
                                                SeedProduct("coda-switch-tactile-36", "Takt Coda 택타일 스위치 36개", "Kadenz 택타일 모델에 들어가는 것과 같은 스위치 36개입니다. 걸림이 또렷하고 5핀이라 핫스왑 기판에 그대로 꽂습니다. 입력 압력은 55g입니다.", 24000, 72, true, "/images/products/coda-switch-tactile-36.webp"),
                                                SeedProduct("coda-keycap-pbt-white", "Takt Coda PBT 키캡 세트 화이트", "Coda PBT 키캡 세트의 흰색 구성입니다. 134키 이중사출이고 60%부터 풀배열까지 맞습니다. 글자는 회색입니다.", 39000, 35, true, "/images/products/coda-keycap-pbt-white.webp"),
                                                SeedProduct("coda-switch-silent-36", "Takt Coda 저소음 리니어 스위치 36개", "스템에 완충재를 넣어 바닥을 치는 소리를 줄인 리니어 스위치 36개입니다. 5핀이고 입력 압력은 42g입니다. 늦은 밤이나 방송 중에 맞습니다.", 27000, 54, true, "/images/products/coda-switch-silent-36.webp"),
                                                SeedProduct("coda-keycap-pbt-gray", "Takt Coda PBT 키캡 세트 그레이", "PBT 키캡 세트의 회색 구성입니다. 이중사출 각인과 체리 프로파일, 129키 구성은 같습니다.", 39000, 28, true, "/images/products/coda-keycap-pbt-gray.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "손목 받침",
                                        products =
                                            listOf(
                                                SeedProduct("coda-wrist-rest-tkl", "Takt Coda 손목 받침 TKL", "텐키리스 키보드 폭에 맞춘 메모리폼 손목 받침입니다. 겉은 인조 가죽이고 바닥은 미끄럼 방지 고무입니다.", 29000, 55, true, "/images/products/coda-wrist-rest-tkl.webp"),
                                                SeedProduct("coda-wrist-rest-full", "Takt Coda 손목 받침 풀배열", "풀배열 키보드 폭에 맞춘 메모리폼 손목 받침입니다. TKL 모델과 같은 소재이고 길이는 440mm입니다.", 33000, 38, true, "/images/products/coda-wrist-rest-full.webp"),
                                                SeedProduct("coda-wrist-rest-mouse", "Takt Coda 마우스 손목 받침", "마우스를 쥔 손목 아래에 두는 작은 메모리폼 받침입니다. 바닥이 미끄러워 손과 함께 움직입니다.", 15000, 95, true, "/images/products/coda-wrist-rest-mouse.webp"),
                                                SeedProduct("coda-wrist-rest-75", "Takt Coda 손목 받침 75%", "75%와 60% 키보드 폭에 맞춘 메모리폼 손목 받침입니다. 길이 320mm이고 소재는 TKL 모델과 같습니다.", 27000, 41, true, "/images/products/coda-wrist-rest-75.webp"),
                                                SeedProduct("coda-wrist-rest-tkl-walnut", "Takt Coda 손목 받침 TKL 월넛", "호두나무를 깎아 만든 텐키리스 폭의 손목 받침입니다. 표면에 오일을 먹였고 바닥에 미끄럼 방지 패드를 붙였습니다.", 39000, 16, true, "/images/products/coda-wrist-rest-tkl-walnut.webp"),
                                                SeedProduct("coda-wrist-rest-full-walnut", "Takt Coda 손목 받침 풀배열 월넛", "호두나무를 깎아 만든 풀배열 폭의 손목 받침입니다. 표면에 오일을 먹였고 바닥에 미끄럼 방지 패드를 붙였습니다.", 45000, 11, true, "/images/products/coda-wrist-rest-full-walnut.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "마우스 액세서리",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "마우스 번지 · 그립",
                                        products =
                                            listOf(
                                                SeedProduct("coda-bungee", "Takt Coda 마우스 번지", "유선 마우스의 케이블을 들어 올려 끌림을 없애는 번지입니다. 무게추가 든 받침과 스프링 암으로 케이블을 잡습니다.", 25000, 40, true, "/images/products/coda-bungee.webp"),
                                                SeedProduct("coda-grip-tape", "Takt Coda 그립 테이프", "Akzent와 Synkope의 모양에 맞춰 잘라 둔 미끄럼 방지 그립 테이프입니다. 두께 0.5mm이고 떼어도 자국이 남지 않습니다.", 9900, 200, true, null),
                                                SeedProduct("coda-ptfe-feet", "Takt Coda PTFE 피트", "Akzent와 Synkope의 바닥에 붙이는 교체용 PTFE 피트 두 벌입니다. 두께 0.8mm이고 가장자리를 둥글게 깎았습니다.", 12000, 130, true, "/images/products/coda-ptfe-feet.webp"),
                                                SeedProduct("coda-bungee-white", "Takt Coda 마우스 번지 화이트", "마우스 번지의 흰색 모델입니다. 무게추 받침과 스프링 암은 같습니다.", 25000, 22, true, "/images/products/coda-bungee-white.webp"),
                                                SeedProduct("coda-grip-tape-white", "Takt Coda 그립 테이프 화이트", "그립 테이프의 흰색 구성입니다. Akzent와 Synkope의 화이트 모델에 맞춰 잘라 두었고 두께는 0.5mm입니다.", 9900, 120, true, "/images/products/coda-grip-tape-white.webp"),
                                                SeedProduct("coda-ptfe-feet-dots", "Takt Coda PTFE 도트 피트", "지름 6mm의 둥근 PTFE 피트 스무 개입니다. 마우스 바닥의 원하는 자리에 붙여 씁니다. 두께는 0.8mm입니다.", 9900, 74, true, "/images/products/coda-ptfe-feet-dots.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "충전 독",
                                        products =
                                            listOf(
                                                SeedProduct("coda-charge-dock", "Takt Coda 무선 충전 독", "Akzent와 Synkope 무선 모델을 올려 두면 충전되는 자석식 독입니다. 2.4GHz 동글을 독에 꽂아 수신 거리를 줄일 수 있습니다.", 49000, 27, true, "/images/products/coda-charge-dock.webp"),
                                                SeedProduct("coda-charge-stand-rondo", "Takt Coda 충전 스탠드 Rondo", "Rondo 무선 게임패드를 세워 두면 충전되는 스탠드입니다. 접점이 자석이라 올려 두기만 하면 붙습니다. Rondo Pro에는 같은 스탠드가 들어 있습니다.", 39000, 25, true, "/images/products/coda-charge-stand-rondo.webp"),
                                                SeedProduct("coda-charge-dock-duo", "Takt Coda 듀얼 충전 독", "무선 마우스와 Rondo 게임패드를 함께 올려 충전하는 독입니다. 자석 접점 두 자리와 USB-A 단자 하나가 있고 USB-C로 전원을 받습니다.", 69000, 18, true, "/images/products/coda-charge-dock-duo.webp"),
                                                SeedProduct("coda-charge-dock-white", "Takt Coda 무선 충전 독 화이트", "무선 충전 독의 흰색 모델입니다. 자석 접점과 동글을 꽂는 USB 단자는 같습니다.", 49000, 19, true, "/images/products/coda-charge-dock-white.webp"),
                                                SeedProduct("coda-charge-stand-rondo-white", "Takt Coda 충전 스탠드 Rondo 화이트", "Rondo 충전 스탠드의 흰색 모델입니다. 자석 접점과 USB-C 전원은 같습니다.", 39000, 14, true, "/images/products/coda-charge-stand-rondo-white.webp"),
                                                SeedProduct("coda-charge-dock-duo-white", "Takt Coda 듀얼 충전 독 화이트", "듀얼 충전 독의 흰색 모델입니다. 마우스와 게임패드를 함께 올리는 자리 둘과 USB-C 전원은 같습니다.", 69000, 10, true, "/images/products/coda-charge-dock-duo-white.webp"),
                                            ),
                                    ),
                                ),
                        ),
                        SeedCategory(
                            name = "거치 · 정리",
                            children =
                                listOf(
                                    SeedCategory(
                                        name = "헤드셋 스탠드",
                                        products =
                                            listOf(
                                                SeedProduct("coda-headset-stand", "Takt Coda 헤드셋 스탠드", "알루미늄 기둥에 무게추 받침을 단 헤드셋 스탠드입니다. 받침에 USB-A 단자 두 개가 있어 동글이나 충전 케이블을 꽂습니다.", 35000, 42, true, "/images/products/coda-headset-stand.webp"),
                                                SeedProduct("coda-headset-hanger", "Takt Coda 헤드셋 행어", "책상 상판에 클램프로 물리는 헤드셋 걸이입니다. 두께 40mm까지의 상판에 맞고 걸이가 돌아가 책상 아래로 넣어 둘 수 있습니다.", 15000, 90, true, "/images/products/coda-headset-hanger.webp"),
                                                SeedProduct("coda-headset-stand-white", "Takt Coda 헤드셋 스탠드 화이트", "Coda 헤드셋 스탠드의 흰색 모델입니다. 알루미늄 기둥과 무게추 받침, USB-A 단자 두 개는 같습니다.", 35000, 24, true, "/images/products/coda-headset-stand-white.webp"),
                                                SeedProduct("coda-headset-stand-dual", "Takt Coda 듀얼 헤드셋 스탠드", "헤드셋 두 개를 양쪽에 거는 스탠드입니다. 알루미늄 기둥 위에 걸이가 좌우로 나 있고 받침에 USB-A 단자 두 개가 있습니다.", 45000, 17, true, "/images/products/coda-headset-stand-dual.webp"),
                                                SeedProduct("coda-headset-hanger-dual", "Takt Coda 듀얼 헤드셋 행어", "헤드셋 두 개를 거는 클램프식 걸이입니다. 걸이 두 개가 따로 돌아가고 두께 40mm까지의 상판에 맞습니다.", 19000, 46, true, "/images/products/coda-headset-hanger-dual.webp"),
                                                SeedProduct("coda-headset-stand-dual-white", "Takt Coda 듀얼 헤드셋 스탠드 화이트", "듀얼 헤드셋 스탠드의 흰색 모델입니다. 헤드셋 두 개를 거는 가로대와 무게를 실은 받침은 같습니다.", 45000, 15, true, "/images/products/coda-headset-stand-dual-white.webp"),
                                            ),
                                    ),
                                    SeedCategory(
                                        name = "케이블",
                                        products =
                                            listOf(
                                                SeedProduct("coda-cable-coiled", "Takt Coda 코일 케이블 USB-C", "키보드에 쓰는 코일형 USB-C 케이블입니다. 길이 1.5m이고 가운데 금속 커넥터를 돌려 분리합니다. 겉은 직조 슬리브입니다.", 29000, 65, true, "/images/products/coda-cable-coiled.webp"),
                                                SeedProduct("coda-cable-paracord", "Takt Coda 파라코드 마우스 케이블", "유선 마우스의 케이블을 가볍게 바꾸는 파라코드 USB-C 케이블입니다. 길이 1.8m이고 Auftakt와 Synkope 유선에 맞습니다.", 19000, 70, true, "/images/products/coda-cable-paracord.webp"),
                                                SeedProduct("coda-cable-coiled-white", "Takt Coda 코일 케이블 USB-C 화이트", "코일 케이블의 흰색 모델입니다. 길이 1.5m, 가운데 금속 커넥터와 직조 슬리브는 같습니다. 화이트 키보드와 맞춥니다.", 29000, 48, true, "/images/products/coda-cable-coiled-white.webp"),
                                                SeedProduct("coda-cable-usbc-2m", "Takt Coda USB-C 케이블 2m", "충전과 데이터에 함께 쓰는 길이 2m의 직조 USB-C 케이블입니다. 60W까지 충전하고 Takt의 무선 제품 전부에 맞습니다.", 15000, 140, true, "/images/products/coda-cable-usbc-2m.webp"),
                                                SeedProduct("coda-cable-coiled-gray", "Takt Coda 코일 케이블 USB-C 그레이", "코일 케이블의 회색 모델입니다. 길이 1.5m와 금속 커넥터, 직조 슬리브는 같습니다.", 29000, 39, true, "/images/products/coda-cable-coiled-gray.webp"),
                                                SeedProduct("coda-cable-usbc-1m", "Takt Coda USB-C 케이블 1m", "직조 슬리브를 씌운 1m USB-C 케이블입니다. 60W 충전과 480Mbps 전송을 지원합니다. 책상 위의 짧은 연결에 맞습니다.", 12000, 105, true, "/images/products/coda-cable-usbc-1m.webp"),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            ),
        )
}
