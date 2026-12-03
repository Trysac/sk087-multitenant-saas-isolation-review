-- inert sample, never executed
-- tenant scoped data lives in orders
select * from orders where tenant_id = 1 and status = 'open';
insert into orders (id, tenant_id) values (1, 1);
