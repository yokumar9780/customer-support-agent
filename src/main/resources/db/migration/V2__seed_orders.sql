INSERT INTO orders (id, customer_name, status, amount, created_at) VALUES
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567890', 'Alice Johnson', 'DELIVERED', 149.99, NOW() - INTERVAL '5 days'),
    ('b2c3d4e5-f6a7-8901-bcde-f12345678901', 'Bob Smith', 'SHIPPED', 89.50, NOW() - INTERVAL '2 days'),
    ('c3d4e5f6-a7b8-9012-cdef-123456789012', 'Alice Johnson', 'PENDING', 29.99, NOW()),
    ('d4e5f6a7-b8c9-0123-defa-234567890123', 'Carol White', 'DELIVERED', 199.00, NOW() - INTERVAL '10 days');
