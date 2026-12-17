
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Notification;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.repository.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public void create(
            String title,
            String message,
            String type,
            Long referenceId
    ) {
        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setReferenceId(referenceId);
        notification.setRead(false);

        repository.save(notification);
    }

    public void createOrderStatusNotification(
            Long orderId,
            String previousStatus,
            String newStatus
    ) {
        String oldStatus = previousStatus != null
                ? previousStatus
                : "Unknown";

        create(
                "Order Status Updated",
                "Order #" + orderId + " status changed from "
                        + oldStatus + " to " + newStatus + ".",
                "ORDER",
                orderId
        );
    }

    public void createLowStockAlert(Product product) {

        if (product.getStockQuantity() == null
                || product.getLowStockThreshold() == null
                || product.getStockQuantity() > product.getLowStockThreshold()) {
            return;
        }

        boolean alreadyExists =
                repository.existsByTypeAndReferenceIdAndReadFalse(
                        "LOW_STOCK",
                        product.getId()
                );

        if (alreadyExists) return;

        create(
                "Low Stock Alert",
                product.getName() + " (" + product.getSku()
                        + ") has only " + product.getStockQuantity()
                        + " units remaining.",
                "LOW_STOCK",
                product.getId()
        );
    }

    @Transactional(readOnly = true)
    public List<Notification> getAll() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Notification> getUnread() {
        return repository.findByReadFalseOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return repository.countByReadFalse();
    }

    public Notification markAsRead(Long id) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notification.setRead(true);
        return repository.save(notification);
    }

    public void markAllAsRead() {
        List<Notification> unread =
                repository.findByReadFalseOrderByCreatedAtDesc();

        unread.forEach(notification -> notification.setRead(true));

        repository.saveAll(unread);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Notification not found"
            );
        }

        repository.deleteById(id);
    }
}
