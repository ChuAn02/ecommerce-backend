INSERT INTO auth_roles (id, code, name) VALUES
    ('00000000-0000-4000-8000-000000000001', 'CUSTOMER', 'Customer'),
    ('00000000-0000-4000-8000-000000000002', 'SELLER', 'Seller'),
    ('00000000-0000-4000-8000-000000000003', 'ADMIN', 'Administrator');

INSERT INTO auth_user_roles (user_id, role_id)
SELECT u.id, r.id
FROM auth_users u
JOIN auth_roles r ON r.code = 'CUSTOMER'
WHERE NOT EXISTS (
    SELECT 1 FROM auth_user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id
);
