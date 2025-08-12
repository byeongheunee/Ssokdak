CC = gcc
CFLAGS = -Wall -O2
LIBS = -lasound -lpthread -lm -lcrypto -lpaho-mqtt3c

TARGET = main
SRCS = main.c mqtt_response.c
OBJS = $(SRCS:.c=.o)

all: $(TARGET)

$(TARGET): $(OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LIBS)

%.o: %.c
	$(CC) $(CFLAGS) -c $<

clean:
	rm -f *.o $(TARGET)
