
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    List<SalesOrder> findByCustomerId(Long customerId);

    List<SalesOrder> findByStatusIgnoreCase(String status);

}
