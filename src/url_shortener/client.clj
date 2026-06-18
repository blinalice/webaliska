(ns url-shortener.client
  (:require [clojure.string :as str])
  (:import [java.net URI URLEncoder]
           [java.net.http HttpClient HttpRequest HttpRequest$BodyPublishers HttpResponse$BodyHandlers]))

(def server-url "http://localhost:8080")
(def http-client (HttpClient/newHttpClient))

(defn encode-path-part
  [value]
  (-> (URLEncoder/encode value "UTF-8")
      (str/replace "+" "%20")))

(defn read-line-trimmed []
  (str/trim (read-line)))

(defn prompt
  [text]
  (print text)
  (flush)
  (read-line-trimmed))

(defn make-request
  [method path]
  (let [request (-> (HttpRequest/newBuilder)
                    (.uri (URI/create (str server-url path)))
                    (.method method (HttpRequest$BodyPublishers/noBody))
                    (.build))]
    (.send http-client request (HttpResponse$BodyHandlers/ofString))))

(defn print-result
  [response]
  (let [status (.statusCode response)
        body (str/trim (.body response))]
    (if (< status 400)
      (println "Ответ:" body)
      (println "Ответ: Ошибка"))))

(defn create-url!
  []
  (let [normal-url (prompt "Введите обычный URL для сокращения: ")
        response (make-request "POST" (str "/" (encode-path-part normal-url)))]
    (print-result response)))

(defn show-url!
  []
  (let [short-url (prompt "Введите короткий URL: ")
        response (make-request "GET" (str "/" (encode-path-part short-url)))]
    (print-result response)))

(defn parse-update-input
  [line]
  (let [[short-url normal-url] (str/split line #"\s+" 2)]
    [(str/trim (or short-url "")) (str/trim (or normal-url ""))]))

(defn update-url!
  []
  (let [[short-url normal-url]
        (parse-update-input
          (prompt "Введите через пробел короткий и обычный URL: "))]
    (if (or (str/blank? short-url) (str/blank? normal-url))
      (println "Ответ: Ошибка")
      (let [path (str "/" (encode-path-part short-url)
                      "/" (encode-path-part normal-url))
            response (make-request "PUT" path)]
        (print-result response)))))

(defn delete-url!
  []
  (let [short-url (prompt "Введите короткий URL: ")
        response (make-request "DELETE" (str "/" (encode-path-part short-url)))]
    (print-result response)))

(defn print-menu
  []
  (println)
  (println "=== URL Shortener ===")
  (println "1. Создать")
  (println "2. Показать")
  (println "3. Изменить")
  (println "4. Удалить")
  (println "5. Выйти"))

(defn normalize-choice
  [choice]
  (-> choice
      str/lower-case
      str/trim))

(defn run-client!
  []
  (println "Клиент URL Shortener")
  (loop []
    (print-menu)
    (let [choice (normalize-choice (prompt "Выберите действие: "))]
      (cond
        (#{"1" "создать"} choice) (do (create-url!) (recur))
        (#{"2" "показать"} choice) (do (show-url!) (recur))
        (#{"3" "изменить"} choice) (do (update-url!) (recur))
        (#{"4" "удалить"} choice) (do (delete-url!) (recur))
        (#{"5" "выйти"} choice) (println "Работа завершена.")
        :else (do
                (println "Ответ: Ошибка")
                (recur))))))
