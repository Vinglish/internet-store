package com.store.service;

import com.store.dto.ApiMapper;
import com.store.dto.CartResponse;
import com.store.dto.OrderResponse;
import com.store.entity.*;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private final SessionFactory sessionFactory;

    public CartService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public CartResponse getCart(Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Cart cart = findCart(session, userId);
            List<CartItem> items = findCartItems(session, cart.getId());

            tx.commit();
            return ApiMapper.toCartResponse(cart, items);
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public CartResponse addItem(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw StoreException.of(StoreErrorCode.INVALID_QUANTITY);
        }

        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            if (session.get(User.class, userId) == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            Cart cart = findCart(session, userId);

            Product product = session.get(Product.class, productId);
            if (product == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, productId);
            }

            CartItem existing = session
                    .createQuery(
                            "FROM CartItem ci WHERE ci.cart.id = :cartId AND ci.product.id = :productId",
                            CartItem.class)
                    .setParameter("cartId", cart.getId())
                    .setParameter("productId", productId)
                    .uniqueResultOptional()
                    .orElse(null);

            if (existing != null) {
                existing.setQuantity(existing.getQuantity() + quantity);
            } else {
                CartItem item = new CartItem();
                item.setCart(cart);
                item.setProduct(product);
                item.setQuantity(quantity);
                session.persist(item);
            }

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }

        return getCart(userId);
    }

    public CartResponse removeItem(Long userId, Long productId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            if (session.get(User.class, userId) == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            Cart cart = findCart(session, userId);

            CartItem item = session
                    .createQuery(
                            "FROM CartItem ci WHERE ci.cart.id = :cartId AND ci.product.id = :productId",
                            CartItem.class)
                    .setParameter("cartId", cart.getId())
                    .setParameter("productId", productId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.PRODUCT_NOT_IN_CART, productId));

            session.remove(item);

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }

        return getCart(userId);
    }

    public OrderResponse checkout(Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            User user = session.get(User.class, userId);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            Wallet wallet = session
                    .createQuery("FROM Wallet w WHERE w.user.id = :userId", Wallet.class)
                    .setParameter("userId", userId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.WALLET_NOT_FOUND, userId));

            Cart cart = findCart(session, userId);
            List<CartItem> items = findCartItems(session, cart.getId());

            if (items.isEmpty()) {
                throw StoreException.of(StoreErrorCode.CART_EMPTY);
            }

            BigDecimal total = BigDecimal.ZERO;
            for (CartItem item : items) {
                Product p = item.getProduct();
                if (p.getStockQuantity() < item.getQuantity()) {
                    throw StoreException.of(StoreErrorCode.INSUFFICIENT_STOCK, p.getName());
                }
                total = total.add(p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }

            if (wallet.getBalance().compareTo(total) < 0) {
                throw StoreException.of(StoreErrorCode.INSUFFICIENT_BALANCE, total, wallet.getBalance());
            }

            ShopOrder order = new ShopOrder();
            order.setUser(user);
            order.setTotalAmount(total);
            order.setStatus(OrderStatus.PAID);
            session.persist(order);

            List<OrderItem> orderItems = new ArrayList<>();
            for (CartItem cartItem : items) {
                Product product = cartItem.getProduct();
                product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());

                OrderItem orderItem = new OrderItem();
                orderItem.setOrder(order);
                orderItem.setProduct(product);
                orderItem.setQuantity(cartItem.getQuantity());
                orderItem.setPriceAtPurchase(product.getPrice());
                session.persist(orderItem);
                orderItems.add(orderItem);

                session.remove(cartItem);
            }

            wallet.setBalance(wallet.getBalance().subtract(total));

            tx.commit();
            return ApiMapper.toOrderResponse(order, orderItems);
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    private Cart findCart(Session session, Long userId) {
        return session
                .createQuery("FROM Cart c WHERE c.user.id = :userId", Cart.class)
                .setParameter("userId", userId)
                .uniqueResultOptional()
                .orElseThrow(() -> StoreException.of(StoreErrorCode.CART_NOT_FOUND, userId));
    }

    private List<CartItem> findCartItems(Session session, Long cartId) {
        return session
                .createQuery(
                        "FROM CartItem ci JOIN FETCH ci.product WHERE ci.cart.id = :cartId",
                        CartItem.class)
                .setParameter("cartId", cartId)
                .getResultList();
    }
}
