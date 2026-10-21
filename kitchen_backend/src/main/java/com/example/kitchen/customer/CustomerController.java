package com.example.kitchen.customer;

import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

// REST Controller for managing Customers
@RestController
@RequestMapping("/Customers")
public class CustomerController {

  @Autowired private CustomerDAO customerDao;

  @Autowired private PasswordEncoder passwordEncoder;

  public CustomerController(CustomerDAO customerDao, PasswordEncoder passwordEncoder) {
    this.customerDao = customerDao;
    this.passwordEncoder = passwordEncoder;
  }

  // GET endpoint to fetch all Customers
  @GetMapping("/by-firstname/{firstName}")
  public Customer getCustomerByFirstName(@PathVariable String firstName) {
    return customerDao.getCustomerByLogin(firstName);
  }

  @PostMapping("/register")
  public ResponseEntity<Customer> insert(@Valid @RequestBody CustomerDto dto) {
    Customer customer = new Customer();
    customer.setFirstName(dto.getFirstName());
    customer.setEmail(dto.getEmail().toLowerCase(Locale.ROOT));
    customer.setPassword(passwordEncoder.encode(dto.getPassword()));
    Customer saved = customerDao.insert(customer);

    saved.setPassword(null);
    return ResponseEntity.ok(saved);
  }
}
