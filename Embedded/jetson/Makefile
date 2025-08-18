# === Compiler & Flags ===
CC      := gcc
CSTD    := -std=c11
CFLAGS  := -Wall -Wextra -O2 $(CSTD) -pthread -D_GNU_SOURCE
LDFLAGS :=
LIBS    := -lpaho-mqtt3c -lcrypto -lm -lasound

# === Binaries ===
BINARIES := main file_sender

# 각 바이너리의 개별 오브젝트 묶음
SUBSCRIBER_OBJS := main.o mqtt_response.o
SENDER_OBJS     := file_sender.o mqtt_send.o

# 자동 의존성
DEPS := $(SUBSCRIBER_OBJS:.o=.d) $(SENDER_OBJS:.o=.d)

# 기본 타겟
all: $(BINARIES)

# 링크 규칙
main: $(SUBSCRIBER_OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LDFLAGS) $(LIBS)

file_sender: $(SENDER_OBJS)
	$(CC) $(CFLAGS) -o $@ $^ $(LDFLAGS) $(LIBS)

# 공통 컴파일 규칙 (+의존성 생성)
%.o: %.c
	$(CC) $(CFLAGS) -MMD -MP -c $< -o $@

-include $(DEPS)

.PHONY: clean
clean:
	rm -f $(BINARIES) $(SUBSCRIBER_OBJS) $(SENDER_OBJS) $(DEPS)

