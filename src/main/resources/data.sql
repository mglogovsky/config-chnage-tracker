INSERT INTO config_changes (id, config_key, previous_value, new_value, change_type, category, criticality, timestamp, description, changed_by, version)
VALUES 
('550e8400-e29b-41d4-a716-446655440001', 'credit.limit.default', NULL, '5000', 'ADD', 'CREDIT_LIMIT', 'MEDIUM', '2025-01-01T10:00:00Z', 'Initial default credit limit', 'system', 0),

('550e8400-e29b-41d4-a716-446655440002', 'credit.limit.premium', NULL, '25000', 'ADD', 'CREDIT_LIMIT', 'HIGH', '2025-01-02T09:00:00Z', 'Premium tier credit limit', 'admin', 0),

('550e8400-e29b-41d4-a716-446655440003', 'approval.auto.threshold', NULL, '1000', 'ADD', 'APPROVAL_POLICY', 'CRITICAL', '2025-01-03T14:30:00Z', 'Auto-approval threshold for small amounts', 'admin', 0),

('550e8400-e29b-41d4-a716-446655440004', 'credit.limit.default', '5000', '7500', 'UPDATE', 'CREDIT_LIMIT', 'MEDIUM', '2025-01-05T11:00:00Z', 'Increased default credit limit', 'admin', 0),

('550e8400-e29b-41d4-a716-446655440005', 'interest.rate.base', NULL, '5.5', 'ADD', 'INTEREST_RATE', 'HIGH', '2025-01-06T08:00:00Z', 'Base interest rate', 'finance-team', 0),

('550e8400-e29b-41d4-a716-446655440006', 'fee.late.payment', NULL, '25', 'ADD', 'FEE_STRUCTURE', 'LOW', '2025-01-07T10:00:00Z', 'Late payment fee', 'finance-team', 0),

('550e8400-e29b-41d4-a716-446655440007', 'risk.score.minimum', NULL, '650', 'ADD', 'RISK_PARAMETER', 'CRITICAL', '2025-01-08T09:00:00Z', 'Minimum risk score for approval', 'risk-team', 0);
