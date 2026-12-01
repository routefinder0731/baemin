CREATE TABLE stores
(
    id                  BIGINT          NOT NULL,   -- Snowflake ID
    owner_id            BIGINT          NOT NULL,   -- 사장님 회원 ID(FK없음, 애플리케이션에서 보장)
    name                VARCHAR(50)     NOT NULL,
    category            VARCHAR(20)     NOT NULL,   -- CHICKEN, PIZZA, KOREAN ...
    status              VARCHAR(20)     NOT NULL,   -- OPEN, CLOSED
    min_order_amount    INT             NOT NULL,   -- 최소 주문 금액(원)
    delivery_fee        INT             NOT NULL,   -- 배달비(원)
    created_at          DATETIME(6)     NOT NULL,
    updated_at          DATETIME(6)     NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_stores_owner_id (owner_id)
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;