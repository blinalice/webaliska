(ns url-shortener.db
  (:require [clojure.java.jdbc :as jdbc]
            [clojure.string :as str]))

(def db-file "url_shortener.db")

(def db-spec
  {:classname "org.sqlite.JDBC"
   :subprotocol "sqlite"
   :subname db-file})

(def alphabet
  "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")

(defn init-db!
  []
  (Class/forName "org.sqlite.JDBC")
  (jdbc/execute! db-spec
                 ["CREATE TABLE IF NOT EXISTS urls
                   (short_url TEXT PRIMARY KEY,
                    normal_url TEXT NOT NULL UNIQUE,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP)"]))

(defn valid-url?
  [url]
  (and (string? url)
       (not (str/blank? url))
       (boolean (re-matches #"https?://.+" url))))

(defn valid-short?
  [short]
  (and (string? short)
       (boolean (re-matches #"[A-Za-z0-9_-]{3,50}" short))))

(defn random-short
  []
  (apply str (repeatedly 6 #(nth alphabet (rand-int (count alphabet))))))

(defn find-by-short
  [short-url]
  (first (jdbc/query db-spec
                     ["SELECT short_url, normal_url FROM urls WHERE short_url = ?"
                      short-url])))

(defn find-by-normal
  [normal-url]
  (first (jdbc/query db-spec
                     ["SELECT short_url, normal_url FROM urls WHERE normal_url = ?"
                      normal-url])))

(defn unique-short
  []
  (loop [attempt 0]
    (when (> attempt 100)
      (throw (ex-info "Cannot generate unique short URL" {})))
    (let [short (random-short)]
      (if (find-by-short short)
        (recur (inc attempt))
        short))))

(defn create!
  [normal-url]
  (when-not (valid-url? normal-url)
    (throw (ex-info "Invalid normal URL" {:type :bad-request})))
  (if-let [existing (find-by-normal normal-url)]
    (:short_url existing)
    (let [short (unique-short)]
      (jdbc/insert! db-spec :urls {:short_url short :normal_url normal-url})
      short)))

(defn get-normal-url
  [short-url]
  (when-let [row (find-by-short short-url)]
    (:normal_url row)))

(defn update!
  [short-url normal-url]
  (when-not (valid-url? normal-url)
    (throw (ex-info "Invalid normal URL" {:type :bad-request})))
  (when-let [existing (find-by-normal normal-url)]
    (when (not= (:short_url existing) short-url)
      (throw (ex-info "Normal URL already exists" {:type :conflict}))))
  (let [result (jdbc/execute! db-spec
                              ["UPDATE urls SET normal_url = ? WHERE short_url = ?"
                               normal-url short-url])]
    (pos? (first result))))

(defn delete!
  [short-url]
  (let [result (jdbc/execute! db-spec
                              ["DELETE FROM urls WHERE short_url = ?" short-url])]
    (pos? (first result))))
