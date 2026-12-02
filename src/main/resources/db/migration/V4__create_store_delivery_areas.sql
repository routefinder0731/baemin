CREATE TABLE store_delivery_areas
(
    dong_code       VARCHAR(10)     NOT NULL,   -- 행정동 코드 (예: 1174010100)
    store_id        BIGINT          NOT NULL,   -- 가게 id

    PRIMARY KEY (dong_code, store_id),      -- 고객: 우리 동네 가게 조회
    INDEX idx_store_delivery_areas_store_id (store_id)  -- 사장님: 내 가게 배달 지역 조회
)   ENGINE = InnoDB
    DEFAULT CHARSET = utf8mb4;