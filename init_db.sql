-- Run this as the postgres superuser
CREATE DATABASE github_repos
    WITH OWNER = postgres
    ENCODING = 'UTF8'
    LC_COLLATE = 'en-US'
    LC_CTYPE = 'en-US'
    TEMPLATE = template0;
