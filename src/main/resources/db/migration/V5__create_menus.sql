CREATE TABLE menus
(
    id              BIGINT              NOT NULL, -- PK(Snowflake)
    store_id        BIGINT              NOT NULL, -- 가게 id
    name            VARCHAR(50)         NOT NULL,
    price           INT                 NOT NULL, -- 가격 (원)
    stock           INT                 NOT NULL, -- 남은 수량
    status          VARCHAR(20)         NOT NULL, -- ON_SALE, SOLD_OUT
    created_at      DATETIME(6)         NOT NULL,
    updated_at      DATETIME(6)         NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_menus_store_id (store_id) -- 가게별 메뉴 목록 조회
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;