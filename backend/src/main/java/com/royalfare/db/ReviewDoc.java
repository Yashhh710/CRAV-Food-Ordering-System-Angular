package com.royalfare.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "reviews")
public class ReviewDoc extends DocEntity {}
