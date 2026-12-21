-- The content of the files is not exported: the service puts a sample in their place (SampleFiles).
UPDATE file SET uri = 'sample';

-- The discovery activity is created by the service itself in every environment
-- (DiscoveryActivity), with its own files.
CREATE TEMP TABLE discovery ON COMMIT DROP AS
  SELECT id FROM activity WHERE id = '5b0e8f2a-3c71-4d96-a8b4-1e7c9d2f6a35';
CREATE TEMP TABLE discovery_file ON COMMIT DROP AS
  SELECT banner_id AS id FROM activity WHERE id IN (SELECT id FROM discovery)
  UNION SELECT file_id FROM activity_files WHERE activity_id IN (SELECT id FROM discovery);
CREATE TEMP TABLE discovery_declared ON COMMIT DROP AS
  SELECT id FROM declared_activity WHERE activity_id IN (SELECT id FROM discovery);
CREATE TEMP TABLE discovery_feedback ON COMMIT DROP AS
  SELECT id FROM feedback WHERE declared_activity IN (SELECT id FROM discovery_declared);

DELETE FROM association
  WHERE id1 IN (SELECT id FROM discovery_declared) OR id2 IN (SELECT id FROM discovery_declared);
DELETE FROM notification WHERE element_id IN (
  SELECT id FROM discovery UNION SELECT id FROM discovery_declared
  UNION SELECT id FROM discovery_feedback);
DELETE FROM feedback_attachments WHERE feedback_id IN (SELECT id FROM discovery_feedback);
DELETE FROM feedback WHERE id IN (SELECT id FROM discovery_feedback);
DELETE FROM declared_activity WHERE id IN (SELECT id FROM discovery_declared);
DELETE FROM activity_authorization_rights WHERE activity_authorization_id IN (
  SELECT id FROM activity_authorization WHERE activity_id IN (SELECT id FROM discovery));
DELETE FROM activity_authorization WHERE activity_id IN (SELECT id FROM discovery);
DELETE FROM activity_links WHERE activity_id IN (SELECT id FROM discovery);
DELETE FROM activity_files WHERE activity_id IN (SELECT id FROM discovery);
DELETE FROM activity_target_institutions WHERE activity_id IN (SELECT id FROM discovery);
DELETE FROM activity_target_groups WHERE activity_id IN (SELECT id FROM discovery);
DELETE FROM activity WHERE id IN (SELECT id FROM discovery);
DELETE FROM file WHERE id IN (SELECT id FROM discovery_file WHERE id IS NOT NULL);
