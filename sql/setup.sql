-- setup.sql: rebuilds the whole Pokébase database from scratch.
--
-- Run from the repository root:
--     psql -U postgres -d pokebase -f sql/setup.sql
--
-- reset drops every Pokébase table, so any data you added through the app is lost.

\set ON_ERROR_STOP on
\encoding UTF8

\echo '== reset'
\ir reset.sql
\echo '== create tables'
\ir create_tables.sql
\echo '== indexes'
\ir indexes.sql
\echo '== sample data'
\ir sample_data.sql
\echo '== verify (changes are rolled back)'
\ir verify_sample_data.sql

\echo ''
\echo 'Setup finished: every check above passed.'
