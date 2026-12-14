-- Ready2Go schema (PostgreSQL 18). Exported from the ready2go database with pg_dump --schema-only on 2026-12-08 (student_document file columns updated 2026-12-14).
-- The app uses ddl-auto=validate: entities must match this file. Run it on an empty database, then db/dev seed for test data.

--
-- PostgreSQL database dump
--


-- Dumped from database version 18.4
-- Dumped by pg_dump version 18.4

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: public; Type: SCHEMA; Schema: -; Owner: -
--

-- *not* creating schema, since initdb creates it


--
-- Name: SCHEMA public; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON SCHEMA public IS '';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: app_user; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.app_user (
    id bigint NOT NULL,
    email character varying(255) NOT NULL,
    password character varying(255) NOT NULL,
    age integer,
    gender character varying(20),
    role character varying(20) DEFAULT 'USER'::character varying NOT NULL,
    is_student boolean DEFAULT false NOT NULL,
    student_valid_until date,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT app_user_gender_check CHECK (((gender)::text = ANY ((ARRAY['MALE'::character varying, 'FEMALE'::character varying, 'OTHER'::character varying])::text[]))),
    CONSTRAINT app_user_role_check CHECK (((role)::text = ANY ((ARRAY['USER'::character varying, 'DRIVER'::character varying, 'ADMIN'::character varying])::text[])))
);


--
-- Name: app_user_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.app_user_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: app_user_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.app_user_id_seq OWNED BY public.app_user.id;


--
-- Name: bus_route; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bus_route (
    id bigint NOT NULL,
    from_city character varying(100) NOT NULL,
    to_city character varying(100) NOT NULL
);


--
-- Name: bus_route_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.bus_route_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: bus_route_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.bus_route_id_seq OWNED BY public.bus_route.id;


--
-- Name: company; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.company (
    id bigint NOT NULL,
    name character varying(255) NOT NULL,
    logo_url character varying(500)
);


--
-- Name: company_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.company_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: company_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.company_id_seq OWNED BY public.company.id;


--
-- Name: payment; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.payment (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    ticket_id bigint,
    amount numeric(10,2) NOT NULL,
    status character varying(20) NOT NULL,
    receipt_number character varying(50),
    card_last4 character varying(4),
    provider_txn_id character varying(255),
    failure_reason character varying(255),
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    refunded_at timestamp without time zone,
    CONSTRAINT payment_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'SUCCESS'::character varying, 'FAILED'::character varying, 'REFUNDED'::character varying])::text[])))
);


--
-- Name: payment_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.payment_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: payment_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.payment_id_seq OWNED BY public.payment.id;


--
-- Name: seat_reservation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.seat_reservation (
    id bigint NOT NULL,
    trip_id bigint NOT NULL,
    user_id bigint NOT NULL,
    ticket_id bigint,
    seat_number integer NOT NULL,
    status character varying(20) DEFAULT 'HELD'::character varying NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT seat_reservation_status_check CHECK (((status)::text = ANY ((ARRAY['HELD'::character varying, 'CONFIRMED'::character varying, 'RELEASED'::character varying])::text[])))
);


--
-- Name: seat_reservation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.seat_reservation_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: seat_reservation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.seat_reservation_id_seq OWNED BY public.seat_reservation.id;


--
-- Name: student_document; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.student_document (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    file_path character varying(500) NOT NULL,
    status character varying(20) DEFAULT 'PENDING'::character varying NOT NULL,
    submitted_at timestamp without time zone DEFAULT now() NOT NULL,
    reviewed_by bigint,
    reviewed_at timestamp without time zone,
    rejection_reason character varying(255),
    original_filename character varying(255),
    content_type character varying(100),
    file_size bigint,
    CONSTRAINT student_document_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying])::text[])))
);


--
-- Name: student_document_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.student_document_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: student_document_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.student_document_id_seq OWNED BY public.student_document.id;


--
-- Name: ticket; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ticket (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    trip_id bigint NOT NULL,
    return_trip_id bigint,
    ticket_type character varying(20) NOT NULL,
    qr_token character varying(255) NOT NULL,
    status character varying(20) DEFAULT 'BOOKED'::character varying NOT NULL,
    seat_number integer,
    return_seat_number integer,
    outbound_used_at timestamp without time zone,
    return_used_at timestamp without time zone,
    expires_at timestamp without time zone,
    original_price numeric(10,2) NOT NULL,
    discount_percent integer DEFAULT 0 NOT NULL,
    final_price numeric(10,2) NOT NULL,
    from_city character varying(100) NOT NULL,
    to_city character varying(100) NOT NULL,
    company_name character varying(255) NOT NULL,
    departure_time timestamp without time zone NOT NULL,
    arrival_time timestamp without time zone NOT NULL,
    return_departure_time timestamp without time zone,
    return_arrival_time timestamp without time zone,
    purchase_date timestamp without time zone DEFAULT now() NOT NULL,
    CONSTRAINT ticket_status_check CHECK (((status)::text = ANY ((ARRAY['OPEN'::character varying, 'BOOKED'::character varying, 'USED'::character varying, 'EXPIRED'::character varying, 'REFUNDED'::character varying])::text[]))),
    CONSTRAINT ticket_ticket_type_check CHECK (((ticket_type)::text = ANY ((ARRAY['ONE_WAY'::character varying, 'RETURN'::character varying])::text[])))
);


--
-- Name: ticket_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ticket_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ticket_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ticket_id_seq OWNED BY public.ticket.id;


--
-- Name: trip; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.trip (
    id bigint NOT NULL,
    route_id bigint NOT NULL,
    company_id bigint NOT NULL,
    departure_time timestamp without time zone NOT NULL,
    arrival_time timestamp without time zone NOT NULL,
    total_seats integer NOT NULL,
    available_seats integer NOT NULL,
    price numeric(10,2) NOT NULL,
    return_price numeric(10,2),
    status character varying(20) DEFAULT 'SCHEDULED'::character varying NOT NULL,
    cancel_reason character varying(255),
    cancelled_at timestamp without time zone,
    version bigint DEFAULT 0 NOT NULL,
    CONSTRAINT trip_available_seats_check CHECK ((available_seats >= 0)),
    CONSTRAINT trip_status_check CHECK (((status)::text = ANY ((ARRAY['SCHEDULED'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT trip_total_seats_check CHECK ((total_seats > 0))
);


--
-- Name: trip_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.trip_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: trip_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.trip_id_seq OWNED BY public.trip.id;


--
-- Name: app_user id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user ALTER COLUMN id SET DEFAULT nextval('public.app_user_id_seq'::regclass);


--
-- Name: bus_route id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bus_route ALTER COLUMN id SET DEFAULT nextval('public.bus_route_id_seq'::regclass);


--
-- Name: company id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.company ALTER COLUMN id SET DEFAULT nextval('public.company_id_seq'::regclass);


--
-- Name: payment id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payment ALTER COLUMN id SET DEFAULT nextval('public.payment_id_seq'::regclass);


--
-- Name: seat_reservation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.seat_reservation ALTER COLUMN id SET DEFAULT nextval('public.seat_reservation_id_seq'::regclass);


--
-- Name: student_document id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.student_document ALTER COLUMN id SET DEFAULT nextval('public.student_document_id_seq'::regclass);


--
-- Name: ticket id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket ALTER COLUMN id SET DEFAULT nextval('public.ticket_id_seq'::regclass);


--
-- Name: trip id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trip ALTER COLUMN id SET DEFAULT nextval('public.trip_id_seq'::regclass);


--
-- Name: app_user app_user_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user
    ADD CONSTRAINT app_user_email_key UNIQUE (email);


--
-- Name: app_user app_user_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.app_user
    ADD CONSTRAINT app_user_pkey PRIMARY KEY (id);


--
-- Name: bus_route bus_route_from_city_to_city_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bus_route
    ADD CONSTRAINT bus_route_from_city_to_city_key UNIQUE (from_city, to_city);


--
-- Name: bus_route bus_route_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bus_route
    ADD CONSTRAINT bus_route_pkey PRIMARY KEY (id);


--
-- Name: company company_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.company
    ADD CONSTRAINT company_pkey PRIMARY KEY (id);


--
-- Name: payment payment_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payment
    ADD CONSTRAINT payment_pkey PRIMARY KEY (id);


--
-- Name: payment payment_receipt_number_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payment
    ADD CONSTRAINT payment_receipt_number_key UNIQUE (receipt_number);


--
-- Name: seat_reservation seat_reservation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.seat_reservation
    ADD CONSTRAINT seat_reservation_pkey PRIMARY KEY (id);


--
-- Name: student_document student_document_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.student_document
    ADD CONSTRAINT student_document_pkey PRIMARY KEY (id);


--
-- Name: ticket ticket_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket
    ADD CONSTRAINT ticket_pkey PRIMARY KEY (id);


--
-- Name: ticket ticket_qr_token_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket
    ADD CONSTRAINT ticket_qr_token_key UNIQUE (qr_token);


--
-- Name: trip trip_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trip
    ADD CONSTRAINT trip_pkey PRIMARY KEY (id);


--
-- Name: idx_reservation_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_reservation_expiry ON public.seat_reservation USING btree (status, expires_at);


--
-- Name: idx_student_doc_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_student_doc_status ON public.student_document USING btree (status);


--
-- Name: idx_ticket_status_expiry; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ticket_status_expiry ON public.ticket USING btree (status, expires_at);


--
-- Name: idx_ticket_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ticket_user ON public.ticket USING btree (user_id);


--
-- Name: idx_trip_route_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_trip_route_time ON public.trip USING btree (route_id, departure_time);


--
-- Name: uq_active_seat; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_active_seat ON public.seat_reservation USING btree (trip_id, seat_number) WHERE ((status)::text = ANY ((ARRAY['HELD'::character varying, 'CONFIRMED'::character varying])::text[]));


--
-- Name: uq_user_active_trip; Type: INDEX; Schema: public; Owner: -
-- One ticket per user per trip (outbound and return legs alike).
--

CREATE UNIQUE INDEX uq_user_active_trip ON public.seat_reservation USING btree (trip_id, user_id) WHERE ((status)::text = ANY ((ARRAY['HELD'::character varying, 'CONFIRMED'::character varying])::text[]));


--
-- Name: payment payment_ticket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payment
    ADD CONSTRAINT payment_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES public.ticket(id);


--
-- Name: payment payment_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payment
    ADD CONSTRAINT payment_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(id);


--
-- Name: seat_reservation seat_reservation_ticket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.seat_reservation
    ADD CONSTRAINT seat_reservation_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES public.ticket(id);


--
-- Name: seat_reservation seat_reservation_trip_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.seat_reservation
    ADD CONSTRAINT seat_reservation_trip_id_fkey FOREIGN KEY (trip_id) REFERENCES public.trip(id);


--
-- Name: seat_reservation seat_reservation_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.seat_reservation
    ADD CONSTRAINT seat_reservation_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(id);


--
-- Name: student_document student_document_reviewed_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.student_document
    ADD CONSTRAINT student_document_reviewed_by_fkey FOREIGN KEY (reviewed_by) REFERENCES public.app_user(id);


--
-- Name: student_document student_document_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.student_document
    ADD CONSTRAINT student_document_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(id);


--
-- Name: ticket ticket_return_trip_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket
    ADD CONSTRAINT ticket_return_trip_id_fkey FOREIGN KEY (return_trip_id) REFERENCES public.trip(id);


--
-- Name: ticket ticket_trip_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket
    ADD CONSTRAINT ticket_trip_id_fkey FOREIGN KEY (trip_id) REFERENCES public.trip(id);


--
-- Name: ticket ticket_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ticket
    ADD CONSTRAINT ticket_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.app_user(id);


--
-- Name: trip trip_company_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trip
    ADD CONSTRAINT trip_company_id_fkey FOREIGN KEY (company_id) REFERENCES public.company(id);


--
-- Name: trip trip_route_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.trip
    ADD CONSTRAINT trip_route_id_fkey FOREIGN KEY (route_id) REFERENCES public.bus_route(id);


--
-- PostgreSQL database dump complete
--


