from flask_sqlalchemy import SQLAlchemy
from sqlalchemy import event

db = SQLAlchemy()


def enable_sqlite_foreign_keys(app):
    with app.app_context():
        engine = db.engine

        @event.listens_for(engine, "connect")
        def set_sqlite_pragma(connection, record):
            cursor = connection.cursor()
            cursor.execute("PRAGMA foreign_keys=ON")
            cursor.close()