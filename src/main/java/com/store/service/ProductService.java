package com.store.service;

import com.store.entity.Product;
import com.store.exception.StoreErrorCode;
import com.store.exception.StoreException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {

    private final SessionFactory sessionFactory;

    public ProductService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Product create(String sku, String name, String description, BigDecimal price, int stock) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Product product = new Product();
            product.setSku(sku);
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setStockQuantity(stock);
            session.persist(product);

            tx.commit();
            return product;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public List<Product> findAll() {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            List<Product> products = session
                    .createQuery("FROM Product p ORDER BY p.name", Product.class)
                    .getResultList();

            tx.commit();
            return products;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public Product findById(Long id) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Product product = session.get(Product.class, id);
            if (product == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, id);
            }

            tx.commit();
            return product;
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    public Product update(Long id, String sku, String name, String description, BigDecimal price, int stock) {
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        try {

            Product product = session.get(Product.class, id);
            if (product == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, id);
            }

            product.setSku(sku);
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setStockQuantity(stock);

            tx.commit();
            return product;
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

            Product product = session.get(Product.class, id);
            if (product == null) {
                throw StoreException.of(StoreErrorCode.PRODUCT_NOT_FOUND, id);
            }

            session.remove(product);

            tx.commit();
        } catch (RuntimeException e) {
            tx.rollback();
            throw e;
        } finally {
            session.close();
        }
    }
}
