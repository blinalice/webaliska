(ns url-shortener.server
  (:require [clojure.string :as str]
            [ring.adapter.jetty :refer [run-jetty]]
            [url-shortener.db :as db])
  (:import [java.net URLDecoder]))

(defn decode-path-part
  [value]
  (URLDecoder/decode (or value "") "UTF-8"))

(defn ok
  [body]
  {:status 200
   :headers {"Content-Type" "text/plain; charset=utf-8"}
   :body body})

(defn created
  [body]
  {:status 201
   :headers {"Content-Type" "text/plain; charset=utf-8"}
   :body body})

(defn error-response
  ([status]
   (error-response status "Ошибка"))
  ([status body]
   {:status status
    :headers {"Content-Type" "text/plain; charset=utf-8"}
    :body body}))

(defn raw-path
  [request]
  (subs (:uri request) 1))

(defn create-handler
  [request]
  (let [normal-url (decode-path-part (raw-path request))]
    (if (str/blank? normal-url)
      (error-response 400)
      (created (db/create! normal-url)))))

(defn show-handler
  [request]
  (let [short-url (decode-path-part (raw-path request))]
    (if-let [normal-url (db/get-normal-url short-url)]
      (ok normal-url)
      (error-response 404))))

(defn update-handler
  [request]
  (let [[short-url normal-url] (str/split (raw-path request) #"/" 2)
        short-url (decode-path-part short-url)
        normal-url (decode-path-part normal-url)]
    (if (or (str/blank? short-url) (str/blank? normal-url))
      (error-response 400)
      (if (db/update! short-url normal-url)
        (ok "OK")
        (error-response 404)))))

(defn delete-handler
  [request]
  (let [short-url (decode-path-part (raw-path request))]
    (if (db/delete! short-url)
      (ok "OK")
      (error-response 404))))

(defn app
  [request]
  (try
    (case (:request-method request)
      :post (create-handler request)
      :get (show-handler request)
      :put (update-handler request)
      :delete (delete-handler request)
      (error-response 405))
    (catch Exception e
      (let [type (:type (ex-data e))]
        (case type
          :bad-request (error-response 400)
          :conflict (error-response 409)
          (error-response 500 "Ошибка сервера"))))))

(defn start-server!
  [port]
  (db/init-db!)
  (println (str "Сервер URL Shortener запущен на порту " port))
  (println "Для остановки нажмите Ctrl+C")
  (run-jetty #'app {:port port :join? true}))
