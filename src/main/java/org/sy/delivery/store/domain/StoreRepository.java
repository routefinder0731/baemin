package org.sy.delivery.store.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StoreRepository extends JpaRepository<Store, Long> {
    List<Store> findAllByOwnerId(Long ownerId);

    @Query("""
                select s from Store s
                join   s.deliveryDongCodes d
                where  d = :dongCode
                and    s.status = :status
                and   (:category is null or s.category = :category)
                order by s.id desc
            """
    )
    List<Store> findAllInDong(@Param("dongCode") String dongCode,
                            @Param("status") StoreStatus status,
                            @Param("category") StoreCategory category);
}
