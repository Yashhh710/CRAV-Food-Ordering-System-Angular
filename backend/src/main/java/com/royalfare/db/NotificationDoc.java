package com.royalfare.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class NotificationDoc extends DocEntity {}
