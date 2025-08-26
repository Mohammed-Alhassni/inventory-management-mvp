package com.team7.backend.services;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.team7.backend.entities.Notification;
import com.team7.backend.entities.Product;
import com.team7.backend.entities.User;
import com.team7.backend.repositories.NotificationRepository;
import com.team7.backend.repositories.ProductRepository;
import com.team7.backend.repositories.UserRepository;

@Service
public class NotificationService {

  private final NotificationRepository notificationRepository;
  private final ProductRepository productRepository;
  private final UserRepository userRepository;

  public NotificationService(NotificationRepository notificationRepository,
                             ProductRepository productRepository,
                             UserRepository userRepository) {
    this.notificationRepository = notificationRepository;
    this.productRepository = productRepository;
    this.userRepository = userRepository;
  }

  // 🔹 Create a low stock notification
  public void createLowStockNotification(User user, Product product) {
    String message = "⚠️ Product " + product.getName() + " is low on stock (" + product.getQuantity() + " left)";
    Notification notification = new Notification(user, product, "LOW_STOCK", message);
    notificationRepository.save(notification);
  }

  // 🔹 Scheduled check every 2 seconds
  @Scheduled(fixedRate = 2000)
  public void periodicLowStockCheck() {
    List<Product> products = productRepository.findByDeletedFalse();
    List<User> users = userRepository.findByDeletedFalse(); // ✅ Fetch only non-deleted users

    // 🔹 First, handle existing products
    for (Product product : products) {
      for (User user : users) {
        // Check if there's ANY existing low stock notification for this product and user (read or unread)
        List<Notification> allExistingNotifications = notificationRepository.findByUser(user).stream()
          .filter(n -> n.getProduct().getId().equals(product.getId()) && n.getType().equals("LOW_STOCK"))
          .toList();

        // Check for unread notifications specifically
        List<Notification> unreadNotifications = allExistingNotifications.stream()
          .filter(n -> !n.isRead())
          .toList();

        if (product.getQuantity() <= product.getLowStockThreshold()) {
          // Product is low in stock
          String currentMessage = "⚠️ Product " + product.getName() + " is low on stock (" + product.getQuantity() + " left)";
          
          if (!unreadNotifications.isEmpty()) {
            // Check if quantity changed before updating
            Notification existingNotification = unreadNotifications.get(0);
            if (!existingNotification.getMessage().equals(currentMessage)) {
              // Quantity changed, update the notification
              existingNotification.setMessage(currentMessage);
              notificationRepository.save(existingNotification);
            }
            // If message is the same, do nothing (don't update)
          } else if (!allExistingNotifications.isEmpty()) {
            // There's a read notification, check if quantity changed before reactivating
            Notification existingNotification = allExistingNotifications.get(0);
            if (!existingNotification.getMessage().equals(currentMessage)) {
              // Quantity changed, reactivate and update the notification
              existingNotification.setMessage(currentMessage);
              existingNotification.setRead(false); // Mark as unread again
              notificationRepository.save(existingNotification);
            }
            // If message is the same, keep it as read (don't reactivate)
          } else {
            // No notification exists at all, create new one
            createLowStockNotification(user, product);
          }
        } else {
          // Product is no longer low in stock, mark existing unread notifications as read
          for (Notification notification : unreadNotifications) {
            notification.setRead(true);
            notificationRepository.save(notification);
          }
        }
      }
    }

    // 🔹 Handle notifications for deleted products
    for (User user : users) {
      List<Notification> userNotifications = notificationRepository.findByUserAndReadFalse(user).stream()
        .filter(n -> n.getType().equals("LOW_STOCK"))
        .toList();

      for (Notification notification : userNotifications) {
        // Check if the product still exists
        boolean productExists = products.stream()
          .anyMatch(p -> p.getId().equals(notification.getProduct().getId()));

        if (!productExists) {
          // Product was deleted, mark notification as read
          notification.setRead(true);
          notificationRepository.save(notification);
        }
      }
    }
  }

  // 🔹 Fetch unread notifications for a user
  public List<Notification> getUserNotifications(User user) {
    return notificationRepository.findByUserAndReadFalse(user);
  }

  // 🔹 Mark a notification as read
  public Notification markNotificationAsRead(Long id, User user) {
    Notification notification = notificationRepository.findById(id)
      .orElseThrow(() -> new RuntimeException("Notification not found"));

    if (!notification.getUser().getId().equals(user.getId())) {
      throw new RuntimeException("Not authorized to update this notification");
    }

    notification.setRead(true);
    return notificationRepository.save(notification);
  }
}
