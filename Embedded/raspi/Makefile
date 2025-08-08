CC = gcc
CFLAGS = -Wall -O2
LIBS = -lasound -lpthread -lm

TARGET = main 
SRCS = main.c audio_utils.c
OBJS = $(SRCS:.c=.o)

all: $(TARGET)

$(TARGET): $(OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LIBS)

%.o: %.c
	$(CC) $(CFLAGS) -c $<

clean:
	rm -f *.o $(TARGET)

