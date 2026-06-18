##Инструкция по запуску

1. Сначала ввести данную команду в терминал

lein uberjar

2. Далее вводим:

java -jar target\uberjar\url-shortener-0.1.0-standalone.jar 8080

3. Теперь, если порт открылся, открываем другой терминал в этой же папке и вводим данную команду:

java -jar target\uberjar\url-shortener-0.1.0-standalone.jar
