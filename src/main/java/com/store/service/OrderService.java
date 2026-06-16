package com.store.service;

import com.store.dto.ApiMapper;
import com.store.dto.OrderResponse;
import com.store.entity.OrderItem;
import com.store.entity.OrderStatus;
import com.store.entity.ShopOrder;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class OrderService {

    private final SessionFactory sessionFactory;

    public OrderService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public List<OrderResponse> findAll() {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            List<ShopOrder> orders = session
                    .createQuery(
                            "FROM ShopOrder o JOIN FETCH o.user ORDER BY o.createdAt DESC",
                            ShopOrder.class)
                    .getResultList();

            tx.commit();
            return orders.stream()
                    .map(order -> ApiMapper.toOrderResponse(order, Collections.emptyList()))
                    .toList();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public List<OrderResponse> findByUserId(Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            if (session.get(com.store.entity.User.class, userId) == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            List<ShopOrder> orders = session
                    .createQuery(
                            "FROM ShopOrder o JOIN FETCH o.user WHERE o.user.id = :userId ORDER BY o.createdAt DESC",
                            ShopOrder.class)
                    .setParameter("userId", userId)
                    .getResultList();

            tx.commit();
            return orders.stream()
                    .map(order -> ApiMapper.toOrderResponse(order, Collections.emptyList()))
                    .toList();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public OrderResponse findById(Long id) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ShopOrder order = session
                    .createQuery("FROM ShopOrder o JOIN FETCH o.user WHERE o.id = :id", ShopOrder.class)
                    .setParameter("id", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (order == null) {
                throw StoreException.of(StoreErrorCode.ORDER_NOT_FOUND, id);
            }

            List<OrderItem> items = findOrderItems(session, id);

            tx.commit();
            return ApiMapper.toOrderResponse(order, items);
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ShopOrder order = session
                    .createQuery("FROM ShopOrder o JOIN FETCH o.user WHERE o.id = :id", ShopOrder.class)
                    .setParameter("id", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (order == null) {
                throw StoreException.of(StoreErrorCode.ORDER_NOT_FOUND, id);
            }

            order.setStatus(status);

            List<OrderItem> items = findOrderItems(session, id);

            tx.commit();
            return ApiMapper.toOrderResponse(order, items);
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public void delete(Long id) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ShopOrder order = session
                    .createQuery("FROM ShopOrder o JOIN FETCH o.user WHERE o.id = :id", ShopOrder.class)
                    .setParameter("id", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (order == null) {
                throw StoreException.of(StoreErrorCode.ORDER_NOT_FOUND, id);
            }

            session.createMutationQuery("DELETE FROM OrderItem oi WHERE oi.order.id = :orderId")
                    .setParameter("orderId", id)
                    .executeUpdate();
            session.remove(order);

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    private List<OrderItem> findOrderItems(Session session, Long orderId) {
        return session
                .createQuery(
                        "FROM OrderItem oi JOIN FETCH oi.product WHERE oi.order.id = :orderId",
                        OrderItem.class)
                .setParameter("orderId", orderId)
                .getResultList();
    }
}
