package com.store.service;

import com.store.entity.*;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {

    private final SessionFactory sessionFactory;
    private final PasswordEncoder passwordEncoder;

    public UserService(SessionFactory sessionFactory, PasswordEncoder passwordEncoder) {
        this.sessionFactory = sessionFactory;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String username, String email, String rawPassword, BigDecimal initialBalance) {
        return register(username, email, rawPassword, initialBalance, List.of(Role.USER));
    }

    public User register(String username, String email, String rawPassword, BigDecimal initialBalance, List<Role> roles) {
        List<Role> effectiveRoles = roles == null || roles.isEmpty()
                ? List.of(Role.USER)
                : roles.stream().distinct().toList();
        return register(username, email, rawPassword, initialBalance, effectiveRoles.toArray(Role[]::new));
    }

    public User register(String username, String email, String rawPassword, BigDecimal initialBalance, Role... roles) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            User existing = session
                    .createQuery("FROM User u WHERE u.email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResultOptional()
                    .orElse(null);
            if (existing != null) {
                throw StoreException.of(StoreErrorCode.USER_EMAIL_EXISTS, email);
            }

            User user = new User();
            user.setUsername(username);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode(rawPassword));
            session.persist(user);
            session.flush();

            for (Role role : roles) {
                UsersRole usersRole = new UsersRole();
                usersRole.setUser(user);
                usersRole.setRole(role);
                session.persist(usersRole);
            }

            Wallet wallet = new Wallet();
            wallet.setUser(user);
            wallet.setBalance(initialBalance != null ? initialBalance : BigDecimal.ZERO);
            session.persist(wallet);

            Cart cart = new Cart();
            cart.setUser(user);
            session.persist(cart);

            tx.commit();
            return user;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public User findByEmailForLogin(String email) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            User user = session
                    .createQuery("FROM User u WHERE u.email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResultOptional()
                    .orElse(null);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.INVALID_CREDENTIALS);
            }

            tx.commit();
            return user;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public List<User> findAll() {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            List<User> users = session
                    .createQuery("FROM User u ORDER BY u.id", User.class)
                    .getResultList();

            tx.commit();
            return users;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public List<Role> findRolesByUserId(Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            List<Role> roles = session
                    .createQuery("SELECT ur.role FROM UsersRole ur WHERE ur.user.id = :userId", Role.class)
                    .setParameter("userId", userId)
                    .getResultList();

            tx.commit();
            return roles;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public User findById(Long id) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            User user = session.get(User.class, id);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, id);
            }

            tx.commit();
            return user;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public User update(Long id, String username, String email) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            User user = session.get(User.class, id);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, id);
            }

            User emailTaken = session
                    .createQuery("FROM User u WHERE u.email = :email AND u.id <> :id", User.class)
                    .setParameter("email", email)
                    .setParameter("id", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (emailTaken != null) {
                throw StoreException.of(StoreErrorCode.USER_EMAIL_EXISTS, email);
            }

            user.setUsername(username);
            user.setEmail(email);

            tx.commit();
            return user;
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

            User user = session.get(User.class, id);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, id);
            }

            session.createMutationQuery("DELETE FROM UsersRole ur WHERE ur.user.id = :userId")
                    .setParameter("userId", id)
                    .executeUpdate();

            session.createMutationQuery("DELETE FROM CommentLike l WHERE l.user.id = :userId")
                    .setParameter("userId", id)
                    .executeUpdate();

            session.createMutationQuery("DELETE FROM ProductComment c WHERE c.author.id = :userId")
                    .setParameter("userId", id)
                    .executeUpdate();

            List<ShopOrder> orders = session
                    .createQuery("FROM ShopOrder o WHERE o.user.id = :userId", ShopOrder.class)
                    .setParameter("userId", id)
                    .getResultList();
            for (ShopOrder order : orders) {
                session.createMutationQuery("DELETE FROM OrderItem oi WHERE oi.order.id = :orderId")
                        .setParameter("orderId", order.getId())
                        .executeUpdate();
                session.remove(order);
            }

            Cart cart = session
                    .createQuery("FROM Cart c WHERE c.user.id = :userId", Cart.class)
                    .setParameter("userId", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (cart != null) {
                session.createMutationQuery("DELETE FROM CartItem ci WHERE ci.cart.id = :cartId")
                        .setParameter("cartId", cart.getId())
                        .executeUpdate();
                session.remove(cart);
            }

            Wallet wallet = session
                    .createQuery("FROM Wallet w WHERE w.user.id = :userId", Wallet.class)
                    .setParameter("userId", id)
                    .uniqueResultOptional()
                    .orElse(null);
            if (wallet != null) {
                session.remove(wallet);
            }

            session.remove(user);

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public Wallet findWalletByUserId(Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Wallet wallet = session
                    .createQuery("FROM Wallet w WHERE w.user.id = :userId", Wallet.class)
                    .setParameter("userId", userId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.WALLET_NOT_FOUND, userId));

            tx.commit();
            return wallet;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public Wallet topUpWallet(Long userId, BigDecimal amount) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            if (amount == null || amount.signum() <= 0) {
                throw StoreException.of(StoreErrorCode.INVALID_TOP_UP);
            }

            Wallet wallet = session
                    .createQuery("FROM Wallet w WHERE w.user.id = :userId", Wallet.class)
                    .setParameter("userId", userId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.WALLET_NOT_FOUND, userId));

            wallet.setBalance(wallet.getBalance().add(amount));

            tx.commit();
            return wallet;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }
}
