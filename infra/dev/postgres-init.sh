#!/bin/sh
# 빈 데이터 디렉터리로 처음 뜰 때만 postgres 이미지가 실행한다. 홈서버와 같은 init-databases.sql 로 DB 7개와 commerce_app 롤을 만든다.
set -eu
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres \
    -v app_password="$COMMERCE_APP_PASSWORD" -f /commerce/init-databases.sql
