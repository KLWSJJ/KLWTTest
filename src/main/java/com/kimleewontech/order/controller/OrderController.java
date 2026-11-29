package com.kimleewontech.order.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimleewontech.common.response.ApiResponse;
import com.kimleewontech.common.security.auth.AuthMember;
import com.kimleewontech.order.dto.request.OrderCreateRequest;
import com.kimleewontech.order.dto.response.OrderCreateResponse;
import com.kimleewontech.order.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
@RequestMapping("/api/customer/orders")
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	public ResponseEntity<ApiResponse<OrderCreateResponse>> createOrder(
		@Valid @RequestBody OrderCreateRequest request, @AuthenticationPrincipal AuthMember member) {

		OrderCreateResponse response = orderService.createOrder(request, member);

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, HttpStatus.CREATED));
	}

}
