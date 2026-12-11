INSERT INTO locations (name, city, address, opening_time, closing_time) VALUES ('Sede Centro', 'Bogota', 'Calle 72 # 10-34', '07:00:00', '21:00:00');
INSERT INTO locations (name, city, address, opening_time, closing_time) VALUES ('Sede Norte', 'Medellin', 'Av. Poblado # 15-80', '08:00:00', '20:00:00');

INSERT INTO equipment (name) VALUES ('Proyector 4K');
INSERT INTO equipment (name) VALUES ('Pizarra Interactiva');
INSERT INTO equipment (name) VALUES ('Sistema de Videoconferencia');
INSERT INTO equipment (name) VALUES ('Monitor Dual UltraWide');

INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Sala Andromeda', 'MEETING_ROOM', 12, 50.00, true, 1);
INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Oficina Orion', 'PRIVATE_OFFICE', 6, 40.00, true, 1);
INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Escritorio Focus A', 'DESK', 1, 15.00, true, 1);
INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Sala Boreal', 'MEETING_ROOM', 16, 65.00, true, 2);
INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Oficina Vega', 'PRIVATE_OFFICE', 4, 35.00, true, 2);
INSERT INTO rooms (name, type, capacity, hourly_rate, active, location_id) VALUES ('Sala Mantenimiento', 'MEETING_ROOM', 8, 45.00, false, 2);

INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (2, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (2, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (3, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (5, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (5, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (6, 1);

INSERT INTO additional_services (name, unit_price) VALUES ('Catering Ejecutivo', 25.00);
INSERT INTO additional_services (name, unit_price) VALUES ('Grabacion HD', 30.00);
INSERT INTO additional_services (name, unit_price) VALUES ('Soporte Tecnico Dedicado', 20.00);

INSERT INTO membership_plans (name, included_hours_per_month, overage_discount, max_active_bookings) VALUES ('Plan Basico', 10, 10.00, 2);
INSERT INTO membership_plans (name, included_hours_per_month, overage_discount, max_active_bookings) VALUES ('Plan Profesional', 25, 25.00, 5);
INSERT INTO membership_plans (name, included_hours_per_month, overage_discount, max_active_bookings) VALUES ('Plan Corporativo', 60, 40.00, 10);

INSERT INTO user_accounts (username, password, role) VALUES ('admin', '$2a$10$ftwwZO3Y7WCVQqXuK.ZkmOmRFPOJR8ZT/8eT0uQglhKM8D/.Edl4m', 'ADMIN');
INSERT INTO user_accounts (username, password, role) VALUES ('recepcion', '$2a$10$sh6SxkUifXI.xwfSvMr7BeKqnBdEtZPPhFgMm6fqk32/O7D.l0Giu', 'RECEPTIONIST');
INSERT INTO user_accounts (username, password, role) VALUES ('ana', '$2a$10$RCs65VyoBd1bgxVX5RFxwOQEzknD3oRu3K3GyG31NinCikXX/bXE.', 'MEMBER');
INSERT INTO user_accounts (username, password, role) VALUES ('carlos', '$2a$10$iyCLpqfzyooChJtwv6zcU.6/MWkE1Xgmk2.Z/G0QB.B2ev1TS4p82', 'MEMBER');

INSERT INTO members (document_number, full_name, email, status, membership_plan_id, user_account_id) VALUES ('1001001001', 'Ana Gomez', 'ana.gomez@coworkhub.com', 'ACTIVE', 1, 3);
INSERT INTO members (document_number, full_name, email, status, membership_plan_id, user_account_id) VALUES ('1001001002', 'Carlos Ruiz', 'carlos.ruiz@coworkhub.com', 'ACTIVE', 2, 4);
INSERT INTO members (document_number, full_name, email, status, membership_plan_id, user_account_id) VALUES ('1001001003', 'Laura Mendez', 'laura.mendez@coworkhub.com', 'ACTIVE', 3, NULL);
INSERT INTO members (document_number, full_name, email, status, membership_plan_id, user_account_id) VALUES ('1001001004', 'Diego Torres', 'diego.torres@coworkhub.com', 'ACTIVE', 1, NULL);
INSERT INTO members (document_number, full_name, email, status, membership_plan_id, user_account_id) VALUES ('1001001005', 'Sofia Vargas', 'sofia.vargas@coworkhub.com', 'SUSPENDED', 1, NULL);

INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '11:00:00'), 6, 'COMPLETED', 0.00, 25.00, 25.00, 0.00, 1, 1);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '10:00:00'), TIMESTAMP(CURDATE() - INTERVAL 4 DAY, '13:00:00'), 4, 'COMPLETED', 0.00, 30.00, 30.00, 0.00, 2, 2);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '13:00:00'), 10, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 4, 3);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '14:00:00'), TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '16:00:00'), 1, 'COMPLETED', 0.00, 20.00, 20.00, 0.00, 3, 4);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '12:00:00'), 5, 'CANCELLED', 0.00, 0.00, 0.00, 0.00, 1, 1);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '15:00:00'), TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '17:00:00'), 3, 'CANCELLED', 72.00, 0.00, 72.00, 36.00, 2, 4);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), 8, 'CONFIRMED', 0.00, 55.00, 55.00, 0.00, 1, 1);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '13:00:00'), 4, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 1, 2);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '12:00:00'), 4, 'CONFIRMED', 0.00, 25.00, 25.00, 0.00, 2, 3);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '12:00:00'), 12, 'CONFIRMED', 0.00, 50.00, 50.00, 0.00, 4, 2);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '14:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '16:00:00'), 6, 'PENDING', 0.00, 25.00, 25.00, 0.00, 1, 4);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '12:00:00'), 3, 'PENDING', 0.00, 0.00, 0.00, 0.00, 2, 2);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '15:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '17:00:00'), 1, 'PENDING', 0.00, 0.00, 0.00, 0.00, 3, 3);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '11:00:00'), 2, 'PENDING', 0.00, 20.00, 20.00, 0.00, 5, 3);
INSERT INTO bookings (start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '13:00:00'), 10, 'CONFIRMED', 0.00, 30.00, 30.00, 0.00, 4, 3);

INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 25.00, 1, 1);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 30.00, 2, 2);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 20.00, 4, 3);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 25.00, 7, 1);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 30.00, 7, 2);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 25.00, 9, 1);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 30.00, 10, 2);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 20.00, 10, 3);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 25.00, 11, 1);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 20.00, 14, 3);
INSERT INTO booking_items (quantity, applied_unit_price, booking_id, additional_service_id) VALUES (1, 30.00, 15, 2);
