CREATE TABLE cart_items
(
    id              BIGINT              NOT NULL, -- PK(Snowflake)
    user_id         BIGINT              NOT NULL, -- 고객 id (FK 없음)
    store_id        BIGINT              NOT NULL, -- 담긴 메뉴의 가게 id (한 가게 규칙 확인용, 역정규화)
    menu_id         BIGINT              NOT NULL, -- 메뉴 id (FK 없음)
    quantity        INT                 NOT NULL, -- 수량
    created_at      DATETIME(6)         NOT NULL,
    updated_at      DATETIME(6)         NOT NULL,

    PRIMARY KEY (id),
    CONSTRAINT uk_cart_items_user_menu UNIQUE (user_id, menu_id) -- 같은 메뉴 중복 방지 + 내 장바구니 조회(user_id)
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;