# Seed files

Sample content of the files created by the seeders: each seeded file points to
`target/storage/00000000-0000-0000-0000-000000000000.<extension>`.

The Docker image copies them into `/workspace/app/target/storage`, and Docker copies
them into the storage volume when that volume is empty. Without them, the seeders
write a text placeholder instead.
