package com.seat.booking.system.payment.service.domain.ports.output.repository;

import com.seat.booking.system.domain.valueobject.CustomerId;
import com.seat.booking.system.payment.service.domain.entity.CreditHistory;

import java.util.List;
import java.util.Optional;

public interface CreditHistoryRepository {

    CreditHistory save(CreditHistory creditHistory);

    Optional<List<CreditHistory>> findByCustomerId(CustomerId customerId);
}
