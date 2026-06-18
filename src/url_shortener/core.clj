(ns url-shortener.core
  (:gen-class)
  (:require [url-shortener.client :as client]
            [url-shortener.server :as server]))

(defn parse-port
  [value]
  (try
    (Integer/parseInt value)
    (catch Exception _
      nil)))

(defn -main
  [& args]
  (if-let [port (some-> args first parse-port)]
    (server/start-server! port)
    (client/run-client!)))
