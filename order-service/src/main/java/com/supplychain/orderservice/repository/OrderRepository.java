package com.supplychain.orderservice.repository;

import com.supplychain.orderservice.entity.Order;
import com.supplychain.orderservice.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for Order entity providing CRUD operations and custom query methods.
 * Extends RevisionRepository to support Envers-based audit history.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, RevisionRepository<Order, Long, Long> {

    /**
     * Finds all orders for a given customer ID.
     *
     * @param customerId the customer identifier
     * @return list of orders belonging to the customer
     */
    List<Order> findByCustomerId(String customerId);

    /**
     * Finds all orders with a given status.
     *
     * @param status the order status to filter by
     * @return list of orders matching the status
     */
    List<Order> findByStatus(OrderStatus status);

    /**
     * Finds all orders for a customer with a specific status.
     *
     * @param customerId the customer identifier
     * @param status     the order status
     * @return list of orders matching both criteria
     */
    List<Order> findByCustomerIdAndStatus(String customerId, OrderStatus status);

    /**
     * Finds all orders created between two timestamps.
     *
     * @param start start of the time range
     * @param end   end of the time range
     * @return list of orders created in that range
     */
    @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :start AND :end ORDER BY o.createdAt DESC")
    List<Order> findOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * Counts orders by status.
     *
     * @param status the status to count
     * @return count of orders with that status
     */
    long countByStatus(OrderStatus status);
}
