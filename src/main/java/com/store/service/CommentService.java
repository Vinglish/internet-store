package com.store.service;

import com.store.entity.CommentLike;
import com.store.entity.Product;
import com.store.entity.ProductComment;
import com.store.entity.User;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentService {

    private final SessionFactory sessionFactory;

    public CommentService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public ProductComment addComment(Long productId, Long userId, String text) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Product product = session.get(Product.class, productId);
            if (product == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, productId);
            }
            User author = session.get(User.class, userId);
            if (author == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            ProductComment comment = new ProductComment();
            comment.setProduct(product);
            comment.setAuthor(author);
            comment.setText(text);
            session.persist(comment);
            comment.setLikeCount(0);

            tx.commit();
            return comment;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public List<ProductComment> listByProduct(Long productId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            if (session.get(Product.class, productId) == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, productId);
            }

            List<ProductComment> comments = session
                    .createQuery(
                            "FROM ProductComment c JOIN FETCH c.author "
                                    + "WHERE c.product.id = :pid ORDER BY c.createdAt DESC",
                            ProductComment.class)
                    .setParameter("pid", productId)
                    .getResultList();

            for (ProductComment comment : comments) {
                fillLikeCount(session, comment);
            }

            tx.commit();
            return comments;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public ProductComment findById(Long productId, Long commentId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ProductComment comment = session
                    .createQuery(
                            "FROM ProductComment c JOIN FETCH c.author "
                                    + "WHERE c.id = :id AND c.product.id = :pid",
                            ProductComment.class)
                    .setParameter("id", commentId)
                    .setParameter("pid", productId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.COMMENT_NOT_FOUND, commentId));

            fillLikeCount(session, comment);

            tx.commit();
            return comment;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public ProductComment update(Long productId, Long commentId, String text) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ProductComment comment = session
                    .createQuery(
                            "FROM ProductComment c JOIN FETCH c.author "
                                    + "WHERE c.id = :id AND c.product.id = :pid",
                            ProductComment.class)
                    .setParameter("id", commentId)
                    .setParameter("pid", productId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.COMMENT_NOT_FOUND));

            comment.setText(text);
            fillLikeCount(session, comment);

            tx.commit();
            return comment;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public void delete(Long productId, Long commentId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ProductComment comment = session
                    .createQuery("FROM ProductComment c WHERE c.id = :id AND c.product.id = :pid", ProductComment.class)
                    .setParameter("id", commentId)
                    .setParameter("pid", productId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.COMMENT_NOT_FOUND, commentId));

            session.createMutationQuery("DELETE FROM CommentLike l WHERE l.comment.id = :commentId")
                    .setParameter("commentId", commentId)
                    .executeUpdate();
            session.remove(comment);

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public ProductComment likeComment(Long commentId, Long userId) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            ProductComment comment = session
                    .createQuery(
                            "FROM ProductComment c JOIN FETCH c.author WHERE c.id = :id",
                            ProductComment.class)
                    .setParameter("id", commentId)
                    .uniqueResultOptional()
                    .orElseThrow(() -> StoreException.of(StoreErrorCode.COMMENT_NOT_FOUND, commentId));

            User user = session.get(User.class, userId);
            if (user == null) {
                throw StoreException.of(StoreErrorCode.USER_NOT_FOUND, userId);
            }

            Long existingLikes = session
                    .createQuery(
                            "SELECT COUNT(l) FROM CommentLike l "
                                    + "WHERE l.comment.id = :cid AND l.user.id = :uid",
                            Long.class)
                    .setParameter("cid", commentId)
                    .setParameter("uid", userId)
                    .uniqueResult();
            if (existingLikes != null && existingLikes > 0) {
                throw StoreException.of(StoreErrorCode.COMMENT_ALREADY_LIKED);
            }

            CommentLike like = new CommentLike();
            like.setComment(comment);
            like.setUser(user);
            session.persist(like);

            fillLikeCount(session, comment);

            tx.commit();
            return comment;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    private void fillLikeCount(Session session, ProductComment comment) {
        Long count = session
                .createQuery("SELECT COUNT(l) FROM CommentLike l WHERE l.comment.id = :cid", Long.class)
                .setParameter("cid", comment.getId())
                .uniqueResult();
        comment.setLikeCount(count != null ? count.intValue() : 0);
    }
}
