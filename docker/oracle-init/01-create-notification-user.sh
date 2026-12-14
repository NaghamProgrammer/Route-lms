#!/bin/bash
# Runs once, the first time the Oracle container starts with an empty volume.
# createAppUser is a helper that ships with the gvenzl image: it creates a user
# with standard privileges in the FREEPDB1 database.
createAppUser "${NOTIFY_DB_USER}" "${NOTIFY_DB_PASSWORD}"