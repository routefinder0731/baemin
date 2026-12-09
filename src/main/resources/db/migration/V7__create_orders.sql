CREATE TABLE orders
(
    id              BIGINT              NOT NULL, -- PK(Snowflake)
    user_id         BIGINT              NOT NULL, -- 주문한 고객 id (FK 없음)
    store_id        BIGINT              NOT NULL, -- 주문한 가게 id (FK 없음)
    status          VARCHAR(20)         NOT NULL, -- PENDING_PAYMENT, ORDERED, COOKING ...
    total_amount    INT                 NOT NULL, -- 메뉴 합계 (원)
    delivery_fee    INT                 NOT NULL, -- 주문 순간의 배달비 (스냅샷)
    address         VARCHAR(255)        NOT NULL, -- 배달 주소
    dong_code       VARCHAR(10)         NOT NULL, -- 배달 동네 코드
    ordered_at      DATETIME(6)         NOT NULL, -- 주문 시각
    created_at      DATETIME(6)         NOT NULL,
    updated_at      DATETIME(6)         NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_orders_user_id (user_id) -- 내 주문 목록 조회
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;


CREATE TABLE order_items
(
    id              BIGINT              NOT NULL, -- PK(Snowflake)
    order_id        BIGINT              NOT NULL, -- 주문 id (FK 없음)
    menu_id         BIGINT              NOT NULL, -- 메뉴 id (FK 없음)
    menu_name       VARCHAR(50)         NOT NULL, -- 주문 순간의 메뉴 이름
    unit_price      INT                 NOT NULL, -- 주문 순간의 가격
    quantity        INT                 NOT NULL, -- 수량
    created_at      DATETIME(6)         NOT NULL,
    updated_at      DATETIME(6)         NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_order_items_order_id (order_id) -- 주문 상세의 항목 조회
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;