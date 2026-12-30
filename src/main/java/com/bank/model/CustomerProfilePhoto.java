package com.bank.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "customer_profile_photo", uniqueConstraints = {
        @UniqueConstraint(name = "uq_profile_photo_customer", columnNames = "customer_id")
})
public class CustomerProfilePhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerIdentity customer;

    @Column(name = "content_type", nullable = false, length = 20)
    private String contentType;

    @Lob
    @Column(name = "image_data", nullable = false)
    private byte[] imageData;

    protected CustomerProfilePhoto() {
    }

    public CustomerProfilePhoto(CustomerIdentity customer, String contentType, byte[] imageData) {
        this.customer = customer;
        this.contentType = contentType;
        this.imageData = imageData;
    }

    public Long getId() { return id; }
    public CustomerIdentity getCustomer() { return customer; }
    public String getContentType() { return contentType; }
    public byte[] getImageData() { return imageData; }

    public void replace(String contentType, byte[] imageData) {
        this.contentType = contentType;
        this.imageData = imageData;
    }
}
